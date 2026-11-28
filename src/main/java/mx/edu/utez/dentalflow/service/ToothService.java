package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.tooth.Tooth;
import mx.edu.utez.dentalflow.repository.ToothRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ToothService {
    @Autowired
    private ToothRepository toothRepository;

    public List<Tooth> getAll(){
        return toothRepository.findAllByOrderByFdiNumberAsc();
    }

    public Tooth findById(Integer id){
        return toothRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tooth with ID " + id + " does not exist."));
    }

    public Tooth findByFdiNumber(Byte fdiNumber){
        return toothRepository.findByFdiNumber(fdiNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Tooth with FDI number " + fdiNumber + " does not exist."));
    }
}
