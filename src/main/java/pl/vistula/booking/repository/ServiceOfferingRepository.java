package pl.vistula.booking.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.vistula.booking.domain.ServiceOffering;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, Long> {

    List<ServiceOffering> findAllByOrderByNameAsc();

    List<ServiceOffering> findByActiveOrderByNameAsc(boolean active);
}
