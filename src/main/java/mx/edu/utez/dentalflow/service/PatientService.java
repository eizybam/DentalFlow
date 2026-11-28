package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.PatientDTO;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.patient.Patient;
import mx.edu.utez.dentalflow.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientService {
    @Autowired
    private PatientRepository patientRepository;

    public List<Patient> getAll(){
        return patientRepository.findAll();
    }

    public Patient findById(Long id){
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient with ID " + id + " does not exist."));
    }

    public List<Patient> search(String term){
        if (term == null || term.isBlank()) {
            return getAll();
        }
        String value = term.trim();
        return patientRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(value, value);
    }

    @Transactional
    public Patient createPatient(PatientDTO patientDTO){
        Patient patient = new Patient();
        fill(patient, patientDTO);
        return patientRepository.save(patient);
    }

    @Transactional
    public Patient updatePatient(Long id, PatientDTO patientDTO){
        Patient patient = findById(id);
        fill(patient, patientDTO);
        return patientRepository.save(patient);
    }

    private void fill(Patient patient, PatientDTO patientDTO){
        patient.setFirstName(patientDTO.getFirstName().trim());
        patient.setLastName(patientDTO.getLastName().trim());
        patient.setBirthDate(patientDTO.getBirthDate());
        patient.setPhone(patientDTO.getPhone().trim());
        patient.setEmail(patientDTO.getEmail());
        patient.setAddress(patientDTO.getAddress());
    }
}
