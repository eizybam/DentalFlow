package mx.edu.utez.dentalflow.repository;

import mx.edu.utez.dentalflow.model.plantemplate.PlanTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlanTemplateRepository extends JpaRepository<PlanTemplate, Integer> {
    List<PlanTemplate> findByActiveTrue();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Integer id);
}
