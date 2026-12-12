package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisDetailResponse;
import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;
import com.example.nisstyriapluspes.entity.Diagnosis;
import com.example.nisstyriapluspes.enums.DiagnosisNodeType;
import com.example.nisstyriapluspes.repository.DiagnosisRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiagnosisServiceTest {

    @Mock
    private DiagnosisRepository diagnosisRepository;

    private DiagnosisService diagnosisService;

    @BeforeEach
    void setUp() {
        diagnosisService = new DiagnosisService(diagnosisRepository);
    }

    @Test
    void getChaptersOrdersChaptersByRomanNumeral() {
        Diagnosis ch22 = createDiagnosis(
                1L,
                "U00-U99",
                "XXII. Kapitola - Kódy na osobitné účely (U00-U99)",
                "U00-U99",
                "XXII. Kapitola - Kódy na osobitné účely (U00-U99)",
                null,
                DiagnosisNodeType.CHAPTER,
                false
        );
        Diagnosis ch20 = createDiagnosis(
                2L,
                "V01-Y98",
                "XX. kapitola - Vonkajšie príčiny chorobnosti a úmrtnosti (V01-Y98)",
                "V01-Y98",
                "XX. kapitola - Vonkajšie príčiny chorobnosti a úmrtnosti (V01-Y98)",
                null,
                DiagnosisNodeType.CHAPTER,
                false
        );
        Diagnosis ch1 = createDiagnosis(
                3L,
                "A00-B99",
                "I. kapitola - Infekčné a parazitové choroby (A00-B99)",
                "A00-B99",
                "I. kapitola - Infekčné a parazitové choroby (A00-B99)",
                null,
                DiagnosisNodeType.CHAPTER,
                false
        );

        when(diagnosisRepository.findByNodeTypeOrderByCodeAsc(DiagnosisNodeType.CHAPTER))
                .thenReturn(List.of(ch1, ch22, ch20));

        List<DiagnosisResponse> result = diagnosisService.getChapters();

        assertEquals(3, result.size());
        assertEquals("A00-B99", result.get(0).code());
        assertEquals("V01-Y98", result.get(1).code());
        assertEquals("U00-U99", result.get(2).code());
    }

    @Test
    void getChildrenRejectsBlankOrMissingParentCode() {
        ResponseStatusException blankError = assertThrows(
                ResponseStatusException.class,
                () -> diagnosisService.getChildren("   ")
        );
        assertEquals(HttpStatus.BAD_REQUEST, blankError.getStatusCode());

        when(diagnosisRepository.findByCodeIgnoreCase("Z99.99"))
                .thenReturn(Optional.empty());

        ResponseStatusException notFoundError = assertThrows(
                ResponseStatusException.class,
                () -> diagnosisService.getChildren("Z99.99")
        );
        assertEquals(HttpStatus.NOT_FOUND, notFoundError.getStatusCode());
    }

    @Test
    void searchValidatesPaginationAndReturnsMappedPage() {
        assertThrows(
                ResponseStatusException.class,
                () -> diagnosisService.search("J06", null, true, -1, 20)
        );
        assertThrows(
                ResponseStatusException.class,
                () -> diagnosisService.search("J06", null, true, 0, 101)
        );

        Diagnosis leaf = createDiagnosis(
                10L,
                "J06.0",
                "Akútna laryngofaryngitída",
                "J00-J99",
                "X. kapitola - Choroby dýchacej sústavy (J00-J99)",
                "J06.-",
                DiagnosisNodeType.SUBCATEGORY,
                true
        );

        when(diagnosisRepository.search(
                eq(true),
                eq("j06"),
                eq("j06%"),
                eq("%j06%"),
                eq(true),
                eq("J00-J99"),
                eq(true),
                eq(PageRequest.of(0, 20))
        )).thenReturn(new PageImpl<>(List.of(leaf), PageRequest.of(0, 20), 1));

        Page<DiagnosisResponse> page = diagnosisService.search(
                " J06 ",
                "j00-j99",
                true,
                0,
                20
        );

        assertEquals(1, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertEquals("J06.0", page.getContent().get(0).code());
        assertTrue(page.getContent().get(0).selectable());
    }

    @Test
    void getByIdBuildsBreadcrumbsFromChapterToTarget() {
        Diagnosis chapter = createDiagnosis(
                1L,
                "J00-J99",
                "X. kapitola - Choroby dýchacej sústavy (J00-J99)",
                "J00-J99",
                "X. kapitola - Choroby dýchacej sústavy (J00-J99)",
                null,
                DiagnosisNodeType.CHAPTER,
                false
        );
        Diagnosis group = createDiagnosis(
                2L,
                "J00-J06",
                "Akútne infekcie horných dýchacích ciest",
                "J00-J99",
                chapter.getChapterName(),
                "J00-J99",
                DiagnosisNodeType.GROUP,
                false
        );
        Diagnosis category = createDiagnosis(
                3L,
                "J06.-",
                "Akútne infekcie horných dýchacích ciest na viacerých a bližšie neurčených miestach",
                "J00-J99",
                chapter.getChapterName(),
                "J00-J06",
                DiagnosisNodeType.CATEGORY,
                false
        );
        Diagnosis leaf = createDiagnosis(
                4L,
                "J06.0",
                "Akútna laryngofaryngitída",
                "J00-J99",
                chapter.getChapterName(),
                "J06.-",
                DiagnosisNodeType.SUBCATEGORY,
                true
        );

        when(diagnosisRepository.findById(4L)).thenReturn(Optional.of(leaf));
        when(diagnosisRepository.findByCodeIgnoreCase("J06.-"))
                .thenReturn(Optional.of(category));
        when(diagnosisRepository.findByCodeIgnoreCase("J00-J06"))
                .thenReturn(Optional.of(group));
        when(diagnosisRepository.findByCodeIgnoreCase("J00-J99"))
                .thenReturn(Optional.of(chapter));
        when(diagnosisRepository.findByParentCodeOrderByCodeAsc("J06.0"))
                .thenReturn(List.of());

        DiagnosisDetailResponse detail = diagnosisService.getById(4L);

        assertEquals("J06.0", detail.diagnosis().code());
        assertEquals(
                List.of("J00-J99", "J00-J06", "J06.-", "J06.0"),
                detail.breadcrumbs().stream().map(DiagnosisResponse::code).toList()
        );
    }

    @Test
    void mkch10CatalogueResourceContainsCompleteOfficialHierarchy() throws IOException {
        ClassPathResource resource = new ClassPathResource("db/catalogues/mkch10.tsv");
        assertTrue(resource.exists(), "mkch10.tsv must exist on classpath");

        int total = 0;
        int chapters = 0;
        int selectable = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)
        )) {
            String header = reader.readLine();
            assertNotNull(header);

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split("\t", -1);
                assertEquals(7, parts.length);
                total++;
                if ("CHAPTER".equals(parts[5])) {
                    chapters++;
                }
                if (Boolean.parseBoolean(parts[6])) {
                    selectable++;
                } else {
                    assertTrue(
                            parts[0].contains("-"),
                            "Non-selectable entry should be a range or category header: " + parts[0]
                    );
                }
            }
        }

        assertEquals(20019, total);
        assertEquals(22, chapters);
        assertEquals(17010, selectable);
    }

    private Diagnosis createDiagnosis(
            Long id,
            String code,
            String name,
            String chapterCode,
            String chapterName,
            String parentCode,
            DiagnosisNodeType nodeType,
            boolean selectable
    ) {
        Diagnosis diagnosis = new Diagnosis() {
            @Override
            public Long getId() {
                return id;
            }
        };
        diagnosis.setCode(code);
        diagnosis.setName(name);
        diagnosis.setChapterCode(chapterCode);
        diagnosis.setChapterName(chapterName);
        diagnosis.setParentCode(parentCode);
        diagnosis.setNodeType(nodeType);
        diagnosis.setSelectable(selectable);
        return diagnosis;
    }
}
