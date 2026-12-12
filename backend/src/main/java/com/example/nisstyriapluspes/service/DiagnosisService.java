package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisDetailResponse;
import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;
import com.example.nisstyriapluspes.entity.Diagnosis;
import com.example.nisstyriapluspes.enums.DiagnosisNodeType;
import com.example.nisstyriapluspes.repository.DiagnosisRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class DiagnosisService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final List<String> ROMAN_CHAPTERS = List.of(
            "I", "II", "III", "IV", "V", "VI", "VII", "VIII",
            "IX", "X", "XI", "XII", "XIII", "XIV", "XV", "XVI",
            "XVII", "XVIII", "XIX", "XX", "XXI", "XXII"
    );

    private final DiagnosisRepository diagnosisRepository;

    public DiagnosisService(DiagnosisRepository diagnosisRepository) {
        this.diagnosisRepository = diagnosisRepository;
    }

    @Transactional(readOnly = true)
    public List<DiagnosisResponse> getChapters() {
        return diagnosisRepository
                .findByNodeTypeOrderByCodeAsc(DiagnosisNodeType.CHAPTER)
                .stream()
                .sorted(Comparator
                        .comparingInt((Diagnosis d) ->
                                extractChapterOrder(d.getChapterName()))
                        .thenComparing(Diagnosis::getCode))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DiagnosisResponse> getChildren(String parentCode) {
        if (parentCode == null || parentCode.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Parent diagnosis code is required"
            );
        }

        String normalizedParent = parentCode.trim();
        Diagnosis parent = diagnosisRepository
                .findByCodeIgnoreCase(normalizedParent)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Parent diagnosis code not found"
                ));

        return diagnosisRepository
                .findByParentCodeOrderByCodeAsc(parent.getCode())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<DiagnosisResponse> search(
            String query,
            String chapterCode,
            boolean selectableOnly,
            int page,
            int size
    ) {
        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page index must not be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and " + MAX_PAGE_SIZE
            );
        }

        String sanitizedQuery = sanitizeSearchTerm(query);
        boolean hasQuery = !sanitizedQuery.isEmpty();
        String prefixPattern = hasQuery ? sanitizedQuery + "%" : "%";
        String containsPattern = hasQuery ? "%" + sanitizedQuery + "%" : "%";

        String normalizedChapter = chapterCode == null
                ? ""
                : chapterCode.trim().toUpperCase(Locale.ROOT);
        boolean filterByChapter = !normalizedChapter.isEmpty();

        return diagnosisRepository.search(
                hasQuery,
                sanitizedQuery,
                prefixPattern,
                containsPattern,
                filterByChapter,
                normalizedChapter,
                selectableOnly,
                PageRequest.of(page, size)
        ).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public DiagnosisDetailResponse getById(Long id) {
        Diagnosis diagnosis = diagnosisRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Diagnosis not found"
                ));

        List<DiagnosisResponse> breadcrumbs = buildBreadcrumbs(diagnosis);
        List<DiagnosisResponse> children = diagnosisRepository
                .findByParentCodeOrderByCodeAsc(diagnosis.getCode())
                .stream()
                .map(this::toResponse)
                .toList();

        return new DiagnosisDetailResponse(
                toResponse(diagnosis),
                breadcrumbs,
                children
        );
    }

    public DiagnosisResponse toResponse(Diagnosis diagnosis) {
        return new DiagnosisResponse(
                diagnosis.getId(),
                diagnosis.getCode(),
                diagnosis.getName(),
                diagnosis.getChapterCode(),
                diagnosis.getChapterName(),
                diagnosis.getParentCode(),
                diagnosis.getNodeType().name(),
                diagnosis.isSelectable()
        );
    }

    private List<DiagnosisResponse> buildBreadcrumbs(Diagnosis target) {
        List<DiagnosisResponse> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        Diagnosis current = target;
        while (current != null && visited.add(current.getCode()) && chain.size() < 8) {
            chain.add(toResponse(current));
            String parentCode = current.getParentCode();
            if (parentCode == null || parentCode.isBlank()) {
                break;
            }
            current = diagnosisRepository
                    .findByCodeIgnoreCase(parentCode)
                    .orElse(null);
        }

        Collections.reverse(chain);
        return chain;
    }

    private String sanitizeSearchTerm(String query) {
        if (query == null) {
            return "";
        }
        return query
                .replace("%", "")
                .replace("_", "")
                .trim()
                .toLowerCase(Locale.ROOT);
    }

    private int extractChapterOrder(String chapterName) {
        if (chapterName == null) {
            return Integer.MAX_VALUE;
        }
        int dotIndex = chapterName.indexOf('.');
        if (dotIndex <= 0) {
            return Integer.MAX_VALUE;
        }
        String roman = chapterName
                .substring(0, dotIndex)
                .trim()
                .toUpperCase(Locale.ROOT);
        int index = ROMAN_CHAPTERS.indexOf(roman);
        return index >= 0 ? index : Integer.MAX_VALUE;
    }
}
