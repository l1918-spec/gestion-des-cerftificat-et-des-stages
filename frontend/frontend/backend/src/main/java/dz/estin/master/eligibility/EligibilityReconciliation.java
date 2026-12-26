package dz.estin.master.eligibility;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EligibilityReconciliation implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EligibilityReconciliation.class);

    private final EligibilityService eligibilityService;

    public EligibilityReconciliation(EligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    @Override
    public void run(ApplicationArguments args) {
        reconcile();
    }

    @Scheduled(cron = "${app.eligibility.reconcile-cron:0 30 2 * * *}", zone = "${app.zone}")
    public void reconcile() {
        int inserted = eligibilityService.ensureRowsForAllStudents();
        int recomputed = eligibilityService.recomputeAll();
        log.info("Eligibility reconciliation: {} rows created, {} students recomputed", inserted, recomputed);
    }
}
