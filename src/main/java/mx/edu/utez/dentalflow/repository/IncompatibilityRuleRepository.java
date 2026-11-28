package mx.edu.utez.dentalflow.repository;

import mx.edu.utez.dentalflow.model.incompatibilityrule.IncompatibilityRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncompatibilityRuleRepository extends JpaRepository<IncompatibilityRule, Integer> {
    List<IncompatibilityRule> findByTemplateAIdOrTemplateBId(Integer templateAId, Integer templateBId);

    List<IncompatibilityRule> findByTreatmentAIdOrTreatmentBId(Integer treatmentAId, Integer treatmentBId);
}
