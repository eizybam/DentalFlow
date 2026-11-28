package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.DentistDTO;
import mx.edu.utez.dentalflow.controller.Dtos.DentistScheduleDTO;
import mx.edu.utez.dentalflow.exception.BadRequestException;
import mx.edu.utez.dentalflow.exception.DuplicateResourceException;
import mx.edu.utez.dentalflow.exception.InactiveResourceException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.dentist.Dentist;
import mx.edu.utez.dentalflow.model.dentistschedule.DentistSchedule;
import mx.edu.utez.dentalflow.model.user.User;
import mx.edu.utez.dentalflow.repository.DentistRepository;
import mx.edu.utez.dentalflow.repository.DentistScheduleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class DentistService {
    @Autowired
    private DentistRepository dentistRepository;

    @Autowired
    private DentistScheduleRepository dentistScheduleRepository;

    @Autowired
    private UserService userService;

    public List<Dentist> getAll(){
        return dentistRepository.findAll();
    }

    public List<Dentist> getActive(){
        return dentistRepository.findByActiveTrue();
    }

    public Dentist findById(Integer id){
        return dentistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dentist with ID " + id + " does not exist."));
    }

    public Dentist findActiveById(Integer id){
        Dentist dentist = findById(id);
        if (!dentist.isActive()) {
            throw new InactiveResourceException("Dentist with ID " + id + " is not active and can not receive new appointments.");
        }
        return dentist;
    }

    @Transactional
    public Dentist createDentist(DentistDTO dentistDTO){
        User user = userService.findActiveById(dentistDTO.getUserId());
        if (dentistRepository.existsByUserId(user.getId())) {
            throw new DuplicateResourceException("User with ID " + user.getId() + " is already registered as a dentist.");
        }
        String licenseNumber = dentistDTO.getLicenseNumber().trim();
        if (dentistRepository.existsByLicenseNumber(licenseNumber)) {
            throw new DuplicateResourceException("A dentist with license number " + licenseNumber + " already exists.");
        }

        Dentist dentist = new Dentist();
        dentist.setUser(user);
        dentist.setSpecialty(dentistDTO.getSpecialty());
        dentist.setLicenseNumber(licenseNumber);
        dentist.setActive(dentistDTO.getActive() == null || dentistDTO.getActive());
        return dentistRepository.save(dentist);
    }

    @Transactional
    public Dentist updateDentist(Integer id, DentistDTO dentistDTO){
        Dentist dentist = findById(id);
        String licenseNumber = dentistDTO.getLicenseNumber().trim();
        if (dentistRepository.existsByLicenseNumberAndIdNot(licenseNumber, id)) {
            throw new DuplicateResourceException("A dentist with license number " + licenseNumber + " already exists.");
        }

        dentist.setSpecialty(dentistDTO.getSpecialty());
        dentist.setLicenseNumber(licenseNumber);
        if (dentistDTO.getActive() != null) {
            dentist.setActive(dentistDTO.getActive());
        }
        return dentistRepository.save(dentist);
    }

    @Transactional
    public Dentist changeStatus(Integer id, boolean active){
        Dentist dentist = findById(id);
        dentist.setActive(active);
        return dentistRepository.save(dentist);
    }

    public List<DentistSchedule> getSchedules(Integer dentistId){
        findById(dentistId);
        return dentistScheduleRepository.findByDentistIdOrderByWeekdayAscStartTimeAsc(dentistId);
    }

    @Transactional
    public DentistSchedule addSchedule(Integer dentistId, DentistScheduleDTO scheduleDTO){
        Dentist dentist = findById(dentistId);
        if (!scheduleDTO.getStartTime().isBefore(scheduleDTO.getEndTime())) {
            throw new BadRequestException("Start time must be before end time.");
        }

        boolean overlaps = dentistScheduleRepository.findByDentistIdOrderByWeekdayAscStartTimeAsc(dentistId)
                .stream()
                .filter(schedule -> schedule.getWeekday().equals(scheduleDTO.getWeekday()))
                .anyMatch(schedule -> scheduleDTO.getStartTime().isBefore(schedule.getEndTime())
                        && schedule.getStartTime().isBefore(scheduleDTO.getEndTime()));
        if (overlaps) {
            throw new BadRequestException("The schedule overlaps with another schedule of the same day.");
        }

        DentistSchedule schedule = new DentistSchedule();
        schedule.setDentist(dentist);
        schedule.setWeekday(scheduleDTO.getWeekday());
        schedule.setStartTime(scheduleDTO.getStartTime());
        schedule.setEndTime(scheduleDTO.getEndTime());
        return dentistScheduleRepository.save(schedule);
    }

    @Transactional
    public void removeSchedule(Integer dentistId, Integer scheduleId){
        DentistSchedule schedule = dentistScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule with ID " + scheduleId + " does not exist."));
        if (!schedule.getDentist().getId().equals(dentistId)) {
            throw new ResourceNotFoundException("Schedule with ID " + scheduleId + " does not belong to dentist with ID " + dentistId + ".");
        }
        dentistScheduleRepository.delete(schedule);
    }

    /**
     * If the dentist has no schedules registered, any time is accepted.
     * Otherwise the range must fit inside one of the schedules of that weekday.
     */
    public boolean isWithinSchedule(Integer dentistId, LocalDateTime startsAt, LocalDateTime endsAt){
        List<DentistSchedule> schedules = dentistScheduleRepository.findByDentistIdOrderByWeekdayAscStartTimeAsc(dentistId);
        if (schedules.isEmpty()) {
            return true;
        }
        if (!startsAt.toLocalDate().equals(endsAt.toLocalDate())) {
            return false;
        }
        byte weekday = (byte) startsAt.getDayOfWeek().getValue();
        LocalTime start = startsAt.toLocalTime();
        LocalTime end = endsAt.toLocalTime();
        return schedules.stream()
                .filter(schedule -> schedule.getWeekday() == weekday)
                .anyMatch(schedule -> !start.isBefore(schedule.getStartTime()) && !end.isAfter(schedule.getEndTime()));
    }
}
