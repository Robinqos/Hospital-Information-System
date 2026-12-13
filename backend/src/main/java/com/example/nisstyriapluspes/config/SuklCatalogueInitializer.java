package com.example.nisstyriapluspes.config;

import com.example.nisstyriapluspes.repository.AtcGroupRepository;
import com.example.nisstyriapluspes.repository.MedicationRepository;
import com.example.nisstyriapluspes.service.SuklImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class SuklCatalogueInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuklCatalogueInitializer.class);

    private final AtcGroupRepository atcGroupRepository;
    private final MedicationRepository medicationRepository;
    private final SuklImportService suklImportService;

    public SuklCatalogueInitializer(
            AtcGroupRepository atcGroupRepository,
            MedicationRepository medicationRepository,
            SuklImportService suklImportService) {
        this.atcGroupRepository = atcGroupRepository;
        this.medicationRepository = medicationRepository;
        this.suklImportService = suklImportService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (atcGroupRepository.count() == 0) {
            ClassPathResource atcFile = new ClassPathResource("db/catalogues/atc.csv");
            if (atcFile.exists()) {
                int count = suklImportService.importAtcCsv(atcFile.getInputStream());
                log.info("SÚKL ATC katalóg úspešne naimportovaný ({} záznamov).", count);
            } else {
                log.warn("Súbor db/catalogues/atc.csv nebol nájdený, preskakujem import ATC.");
            }
        }

        if (medicationRepository.count() == 0) {
            ClassPathResource medFile = new ClassPathResource("db/catalogues/zoznam_liekov.csv");
            if (medFile.exists()) {
                int count = suklImportService.importMedicationsCsv(medFile.getInputStream());
                log.info("SÚKL katalóg liekov úspešne naimportovaný ({} záznamov).", count);
            } else {
                log.warn("Súbor db/catalogues/sukl_medications.csv nebol nájdený, preskakujem import liekov.");
            }
        }
    }
}

