package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.PatientAlertDTO;
import mx.edu.utez.dentalflow.controller.Dtos.PatientDTO;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.patient.Patient;
import mx.edu.utez.dentalflow.model.patientalert.PatientAlert;
import mx.edu.utez.dentalflow.repository.PatientAlertRepository;
import mx.edu.utez.dentalflow.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientService {
    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PatientAlertRepository patientAlertRepository;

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

    public List<PatientAlert> getAlerts(Long patientId){
        findById(patientId);
        return patientAlertRepository.findByPatientId(patientId);
    }

    @Transactional
    public PatientAlert addAlert(Long patientId, PatientAlertDTO alertDTO){
        Patient patient = findById(patientId);

        PatientAlert alert = new PatientAlert();
        alert.setPatient(patient);
        alert.setAlertType(alertDTO.getAlertType());
        alert.setDescription(alertDTO.getDescription().trim());
        return patientAlertRepository.save(alert);
    }

    @Transactional
    public void removeAlert(Long patientId, Long alertId){
        PatientAlert alert = patientAlertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert with ID " + alertId + " does not exist."));
        if (!alert.getPatient().getId().equals(patientId)) {
            throw new ResourceNotFoundException("Alert with ID " + alertId + " does not belong to patient with ID " + patientId + ".");
        }
        patientAlertRepository.delete(alert);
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
