import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import {
  Subject,
  catchError,
  debounceTime,
  finalize,
  of,
  switchMap
} from 'rxjs';

import { DiagnosisService } from '../../../core/services/diagnosis.service';
import {
  DiagnosisDetail,
  DiagnosisItem,
  DiagnosisNodeType,
  DiagnosisSearchParams
} from '../../../shared/models/diagnosis.model';

@Component({
  selector: 'app-mkch10-browser',
  imports: [ReactiveFormsModule],
  templateUrl: './mkch10-browser.html',
  styleUrl: './mkch10-browser.scss'
})
export class Mkch10Browser implements OnInit {

  private readonly diagnosisService = inject(DiagnosisService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly selectionEnabled = input<boolean>(true);
  readonly selectedDiagnoses = input<DiagnosisItem[]>([]);

  readonly diagnosisAdded = output<DiagnosisItem>();
  readonly diagnosisRemoved = output<DiagnosisItem>();

  readonly viewMode = signal<'tree' | 'search'>('tree');

  readonly chapters = signal<DiagnosisItem[]>([]);
  readonly chaptersLoading = signal<boolean>(false);

  readonly treeBreadcrumbs = signal<DiagnosisItem[]>([]);
  readonly treeItems = signal<DiagnosisItem[]>([]);
  readonly treeLoading = signal<boolean>(false);

  readonly searchItems = signal<DiagnosisItem[]>([]);
  readonly searchLoading = signal<boolean>(false);
  readonly currentPage = signal<number>(0);
  readonly pageSize = signal<number>(20);
  readonly totalElements = signal<number>(0);
  readonly totalPages = signal<number>(0);

  readonly activeDetail = signal<DiagnosisDetail | null>(null);
  readonly errorMessage = signal<string>('');

  readonly selectedCodes = computed(() =>
    new Set(this.selectedDiagnoses().map(item => item.code))
  );

  readonly filterForm = this.fb.nonNullable.group({
    query: [''],
    chapterCode: [''],
    selectableOnly: [true]
  });

  private readonly searchTrigger$ = new Subject<DiagnosisSearchParams>();

  ngOnInit(): void {
    this.setupSearchPipeline();
    this.loadChapters();
    this.setupFormListeners();
  }

  switchMode(mode: 'tree' | 'search'): void {
    this.errorMessage.set('');
    this.viewMode.set(mode);

    if (mode === 'search' && this.searchItems().length === 0) {
      this.triggerSearch(0);
    }

    if (mode === 'tree' && this.treeBreadcrumbs().length === 0) {
      this.treeItems.set(this.chapters());
    }
  }

  resetToRootChapters(): void {
    this.errorMessage.set('');
    this.activeDetail.set(null);
    this.viewMode.set('tree');
    this.treeBreadcrumbs.set([]);
    this.treeItems.set(this.chapters());
  }

  openTreeNode(node: DiagnosisItem, breadcrumbIndex?: number): void {
    if (node.selectable) {
      this.inspectDiagnosis(node);
      return;
    }

    this.errorMessage.set('');
    this.activeDetail.set(null);
    this.viewMode.set('tree');
    this.treeLoading.set(true);

    const existingCrumbs = this.treeBreadcrumbs();
    const updatedCrumbs =
      breadcrumbIndex !== undefined
        ? existingCrumbs.slice(0, breadcrumbIndex + 1)
        : [...existingCrumbs, node];

    this.diagnosisService
      .getChildren(node.code)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.treeLoading.set(false))
      )
      .subscribe({
        next: children => {
          this.treeBreadcrumbs.set(updatedCrumbs);
          this.treeItems.set(children);
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať podradené položky z číselníka MKCH-10.'
          );
        }
      });
  }

  openInTreeFromSearch(item: DiagnosisItem): void {
    this.errorMessage.set('');
    this.treeLoading.set(true);
    this.viewMode.set('tree');

    this.diagnosisService
      .getDiagnosisDetail(item.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.treeLoading.set(false))
      )
      .subscribe({
        next: detail => {
          this.activeDetail.set(detail);

          if (!detail.diagnosis.selectable && detail.children.length > 0) {
            this.treeBreadcrumbs.set(detail.breadcrumbs);
            this.treeItems.set(detail.children);
            return;
          }

          const parentCrumbs = detail.breadcrumbs.slice(0, -1);
          const directParent = parentCrumbs[parentCrumbs.length - 1];

          if (!directParent) {
            this.treeBreadcrumbs.set([]);
            this.treeItems.set(this.chapters());
            return;
          }

          this.treeBreadcrumbs.set(parentCrumbs);
          this.loadSiblingsForParent(directParent.code);
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa zobraziť vybranú položku v strome MKCH-10.'
          );
        }
      });
  }

  inspectDiagnosis(item: DiagnosisItem): void {
    this.errorMessage.set('');

    this.diagnosisService
      .getDiagnosisDetail(item.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: detail => {
          this.activeDetail.set(detail);
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať detail diagnózy.'
          );
        }
      });
  }

  closeDetail(): void {
    this.activeDetail.set(null);
  }

  clearSearchFilters(): void {
    this.filterForm.setValue(
      {
        query: '',
        chapterCode: '',
        selectableOnly: true
      },
      { emitEvent: false }
    );

    if (this.viewMode() === 'search') {
      this.triggerSearch(0);
    }
  }

  onSearchSubmit(): void {
    this.viewMode.set('search');
    this.triggerSearch(0);
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || this.searchLoading()) {
      return;
    }
    this.triggerSearch(page);
  }

  isSelected(item: DiagnosisItem): boolean {
    return this.selectedCodes().has(item.code);
  }

  toggleDiagnosisSelection(item: DiagnosisItem): void {
    if (!item.selectable || !this.selectionEnabled()) {
      return;
    }

    if (this.isSelected(item)) {
      this.diagnosisRemoved.emit(item);
    } else {
      this.diagnosisAdded.emit(item);
    }
  }

  getNodeTypeLabel(nodeType: DiagnosisNodeType): string {
    switch (nodeType) {
      case 'CHAPTER':
        return 'Kapitola';
      case 'GROUP':
        return 'Skupina';
      case 'CATEGORY':
        return 'Kategória';
      case 'SUBCATEGORY':
        return 'Podkategória';
    }
  }

  private loadChapters(): void {
    this.chaptersLoading.set(true);
    this.treeLoading.set(true);

    this.diagnosisService
      .getChapters()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.chaptersLoading.set(false);
          this.treeLoading.set(false);
        })
      )
      .subscribe({
        next: chapters => {
          this.chapters.set(chapters);
          if (this.treeBreadcrumbs().length === 0) {
            this.treeItems.set(chapters);
          }
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať kapitoly číselníka MKCH-10. Skontrolujte pripojenie k serveru.'
          );
        }
      });
  }

  private loadSiblingsForParent(parentCode: string): void {
    this.treeLoading.set(true);

    this.diagnosisService
      .getChildren(parentCode)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.treeLoading.set(false))
      )
      .subscribe({
        next: siblings => {
          this.treeItems.set(siblings);
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať položky nadradenej kategórie.'
          );
        }
      });
  }

  private setupFormListeners(): void {
    this.filterForm.valueChanges
      .pipe(
        debounceTime(250),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(values => {
        const hasActiveFilter =
          Boolean(values.query && values.query.trim().length > 0) ||
          Boolean(values.chapterCode && values.chapterCode.length > 0);

        if (hasActiveFilter && this.viewMode() !== 'search') {
          this.viewMode.set('search');
        }

        if (this.viewMode() === 'search') {
          this.triggerSearch(0);
        }
      });
  }

  private setupSearchPipeline(): void {
    this.searchTrigger$
      .pipe(
        switchMap(params => {
          this.searchLoading.set(true);
          this.errorMessage.set('');

          return this.diagnosisService.searchDiagnoses(params).pipe(
            catchError(() => {
              this.errorMessage.set(
                'Vyhľadávanie v číselníku MKCH-10 zlyhalo. Skúste to znova.'
              );
              return of(null);
            }),
            finalize(() => this.searchLoading.set(false))
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(response => {
        if (!response) {
          return;
        }
        this.searchItems.set(response.content);
        this.currentPage.set(response.page.number);
        this.totalElements.set(response.page.totalElements);
        this.totalPages.set(response.page.totalPages);
      });
  }

  private triggerSearch(page: number): void {
    const raw = this.filterForm.getRawValue();
    this.searchTrigger$.next({
      query: raw.query,
      chapterCode: raw.chapterCode,
      selectableOnly: raw.selectableOnly,
      page,
      size: this.pageSize()
    });
  }
}
