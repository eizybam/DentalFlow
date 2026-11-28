package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.OfficeDTO;
import mx.edu.utez.dentalflow.exception.DuplicateResourceException;
import mx.edu.utez.dentalflow.exception.InactiveResourceException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.office.Office;
import mx.edu.utez.dentalflow.repository.OfficeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OfficeService {
    @Autowired
    private OfficeRepository officeRepository;

    public List<Office> getAll(){
        return officeRepository.findAll();
    }

    public List<Office> getActive(){
        return officeRepository.findByActiveTrue();
    }

    public Office findById(Integer id){
        return officeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Office with ID " + id + " does not exist."));
    }

    public Office findActiveById(Integer id){
        Office office = findById(id);
        if (!office.isActive()) {
            throw new InactiveResourceException("Office with ID " + id + " is not active.");
        }
        return office;
    }

    @Transactional
    public Office createOffice(OfficeDTO officeDTO){
        String name = officeDTO.getName().trim();
        if (officeRepository.existsByName(name)) {
            throw new DuplicateResourceException("An office with name " + name + " already exists.");
        }

        Office office = new Office();
        office.setName(name);
        office.setDescription(officeDTO.getDescription());
        office.setActive(officeDTO.getActive() == null || officeDTO.getActive());
        return officeRepository.save(office);
    }

    @Transactional
    public Office updateOffice(Integer id, OfficeDTO officeDTO){
        Office office = findById(id);
        String name = officeDTO.getName().trim();
        if (officeRepository.existsByNameAndIdNot(name, id)) {
            throw new DuplicateResourceException("An office with name " + name + " already exists.");
        }

        office.setName(name);
        office.setDescription(officeDTO.getDescription());
        if (officeDTO.getActive() != null) {
            office.setActive(officeDTO.getActive());
        }
        return officeRepository.save(office);
    }

    @Transactional
    public Office changeStatus(Integer id, boolean active){
        Office office = findById(id);
        office.setActive(active);
        return officeRepository.save(office);
    }
}
