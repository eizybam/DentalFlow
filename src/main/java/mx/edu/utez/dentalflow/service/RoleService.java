package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.role.Role;
import mx.edu.utez.dentalflow.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleService {
    @Autowired
    private RoleRepository roleRepository;

    public List<Role> getAll(){
        return roleRepository.findAll();
    }

    public Role findById(Integer id){
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role with ID " + id + " does not exist."));
    }

    public Role findByCode(String code){
        return roleRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Role with code " + code + " does not exist."));
    }
}
