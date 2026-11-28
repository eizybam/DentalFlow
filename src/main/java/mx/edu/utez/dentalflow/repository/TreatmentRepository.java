package mx.edu.utez.dentalflow.repository;

import mx.edu.utez.dentalflow.model.treatment.Treatment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TreatmentRepository extends JpaRepository<Treatment, Integer> {
    List<Treatment> findByActiveTrue();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Integer id);
}
