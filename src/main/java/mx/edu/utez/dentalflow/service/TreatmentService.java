package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.TreatmentDTO;
import mx.edu.utez.dentalflow.exception.DuplicateResourceException;
import mx.edu.utez.dentalflow.exception.InactiveResourceException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.treatment.Treatment;
import mx.edu.utez.dentalflow.repository.TreatmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TreatmentService {
    @Autowired
    private TreatmentRepository treatmentRepository;

    public List<Treatment> getAll(){
        return treatmentRepository.findAll();
    }

    public List<Treatment> getActive(){
        return treatmentRepository.findByActiveTrue();
    }

    public Treatment findById(Integer id){
        return treatmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment with ID " + id + " does not exist."));
    }

    public Treatment findActiveById(Integer id){
        Treatment treatment = findById(id);
        if (!treatment.isActive()) {
            throw new InactiveResourceException("Treatment with ID " + id + " is not active.");
        }
        return treatment;
    }

    @Transactional
    public Treatment createTreatment(TreatmentDTO treatmentDTO){
        String name = treatmentDTO.getName().trim();
        if (treatmentRepository.existsByName(name)) {
            throw new DuplicateResourceException("A treatment with name " + name + " already exists.");
        }

        Treatment treatment = new Treatment();
        fill(treatment, treatmentDTO);
        treatment.setActive(treatmentDTO.getActive() == null || treatmentDTO.getActive());
        return treatmentRepository.save(treatment);
    }

    @Transactional
    public Treatment updateTreatment(Integer id, TreatmentDTO treatmentDTO){
        Treatment treatment = findById(id);
        String name = treatmentDTO.getName().trim();
        if (treatmentRepository.existsByNameAndIdNot(name, id)) {
            throw new DuplicateResourceException("A treatment with name " + name + " already exists.");
        }

        fill(treatment, treatmentDTO);
        if (treatmentDTO.getActive() != null) {
            treatment.setActive(treatmentDTO.getActive());
        }
        return treatmentRepository.save(treatment);
    }

    @Transactional
    public Treatment changeStatus(Integer id, boolean active){
        Treatment treatment = findById(id);
        treatment.setActive(active);
        return treatmentRepository.save(treatment);
    }

    private void fill(Treatment treatment, TreatmentDTO treatmentDTO){
        treatment.setName(treatmentDTO.getName().trim());
        treatment.setDescription(treatmentDTO.getDescription());
        treatment.setEstimatedMinutes(treatmentDTO.getEstimatedMinutes());
        treatment.setPrice(treatmentDTO.getPrice());
        treatment.setRequiresTooth(treatmentDTO.getRequiresTooth());
    }
}
