package pl.vistula.booking.config;

import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.repository.ServiceOfferingRepository;

/**
 * Inserts a demo catalogue when the table is empty, so the application is never
 * a blank page on a fresh database - including right after a redeploy.
 *
 * <p>Only when empty: it must not resurrect services that were deliberately
 * deleted. Disabled in tests via {@code app.booking.seed-demo-data=false}.
 */
@Component
@ConditionalOnProperty(name = "app.booking.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final ServiceOfferingRepository offerings;

    public DemoDataInitializer(ServiceOfferingRepository offerings) {
        this.offerings = offerings;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (offerings.count() > 0) {
            return;
        }
        List<ServiceOffering> demo = List.of(
                new ServiceOffering("Consultation", 30, new BigDecimal("40.00"), true),
                new ServiceOffering("Haircut", 45, new BigDecimal("65.00"), true),
                new ServiceOffering("Colouring", 120, new BigDecimal("180.00"), true),
                new ServiceOffering("Manicure", 60, new BigDecimal("90.00"), true),
                new ServiceOffering("Massage, 90 min", 90, new BigDecimal("210.00"), true),
                new ServiceOffering("Seasonal offer (archived)", 60, new BigDecimal("50.00"), false));
        offerings.saveAll(demo);
        log.info("Inserted {} demo services into an empty catalogue", demo.size());
    }
}
