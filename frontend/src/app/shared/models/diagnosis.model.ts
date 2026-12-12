export type DiagnosisNodeType =
  | 'CHAPTER'
  | 'GROUP'
  | 'CATEGORY'
  | 'SUBCATEGORY';

export interface DiagnosisItem {
  id: number;
  code: string;
  name: string;
  chapterCode: string;
  chapterName: string;
  parentCode: string | null;
  nodeType: DiagnosisNodeType;
  selectable: boolean;
}

export interface DiagnosisDetail {
  diagnosis: DiagnosisItem;
  breadcrumbs: DiagnosisItem[];
  children: DiagnosisItem[];
}

export interface DiagnosisSearchParams {
  query?: string;
  chapterCode?: string;
  selectableOnly?: boolean;
  page?: number;
  size?: number;
}
