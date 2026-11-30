package br.com.kenzowebstudio.agenda_virtual.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import br.com.kenzowebstudio.agenda_virtual.dto.EventRequest;
import br.com.kenzowebstudio.agenda_virtual.dto.EventResponse;
import br.com.kenzowebstudio.agenda_virtual.dto.StudentResponse;
import br.com.kenzowebstudio.agenda_virtual.exception.ResourceNotFoundException;
import br.com.kenzowebstudio.agenda_virtual.model.Event;
import br.com.kenzowebstudio.agenda_virtual.model.Student;
import br.com.kenzowebstudio.agenda_virtual.model.User;
import br.com.kenzowebstudio.agenda_virtual.repository.EventRepository;
import br.com.kenzowebstudio.agenda_virtual.repository.StudentRepository;
import br.com.kenzowebstudio.agenda_virtual.repository.MediaRepository;
import br.com.kenzowebstudio.agenda_virtual.model.Media;
import org.springframework.transaction.annotation.Transactional;
import br.com.kenzowebstudio.agenda_virtual.model.EventStatus;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final StudentRepository studentRepository;
    private final MediaRepository mediaRepository;
    private final NotificationService notificationService;

    public EventService(
            EventRepository eventRepository,
            StudentRepository studentRepository,
            MediaRepository mediaRepository,
            NotificationService notificationService) {

        this.eventRepository = eventRepository;
        this.studentRepository = studentRepository;
        this.mediaRepository = mediaRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public EventResponse create(EventRequest request, User user) {

        validateEventTimes(request);
        validateEventBanner(request);
        Set<String> turmas = validateAndNormalizeTurmas(request);
        LocalDateTime now = LocalDateTime.now();

        Set<Student> students = findStudentsByIds(request.studentIds());

        Media bannerMedia = findBannerMediaById(request.bannerMediaId());

        Event event = Event.builder()
                .titulo(request.titulo())
                .descricao(request.descricao())
                .data(request.data())
                .horaInicio(request.horaInicio())
                .horaFim(request.horaFim())
                .local(request.local())
                .observacoes(request.observacoes())
                .whatsappUrl(request.whatsappUrl())
                .bannerUrl(request.bannerUrl())
                .bannerMedia(bannerMedia)
                .status(request.status())
                .createdBy(user)
                .createdAt(now)
                .updatedAt(now)
                .students(students)
                .paraTodos(request.paraTodos())
                .turmas(turmas)
                .build();

        Event savedEvent = eventRepository.save(event);

        if (savedEvent.getStatus() == EventStatus.AGENDADO) {
            notificationService.notifyEvent(savedEvent);
        }

        return toResponse(savedEvent);

    }

    @Transactional
    public EventResponse update(Long id, EventRequest request) {

        validateEventTimes(request);
        validateEventBanner(request);
        Set<String> turmas = validateAndNormalizeTurmas(request);

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado!"));

        EventStatus statusAnterior = event.getStatus();

        Set<Student> students = findStudentsByIds(request.studentIds());

        Media bannerMedia = findBannerMediaById(request.bannerMediaId());

        event.setTitulo(request.titulo());
        event.setDescricao(request.descricao());
        event.setData(request.data());
        event.setHoraInicio(request.horaInicio());
        event.setHoraFim(request.horaFim());
        event.setLocal(request.local());
        event.setObservacoes(request.observacoes());
        event.setWhatsappUrl(request.whatsappUrl());
        event.setBannerUrl(request.bannerUrl());
        event.setBannerMedia(bannerMedia);
        event.setStatus(request.status());
        event.setStudents(students);
        event.setParaTodos(request.paraTodos());
        event.setTurmas(turmas);
        event.setUpdatedAt(LocalDateTime.now());

        Event updatedEvent = eventRepository.save(event);

        if (statusAnterior != EventStatus.AGENDADO
                && updatedEvent.getStatus() == EventStatus.AGENDADO) {

            notificationService.notifyEvent(updatedEvent);
        }

        return toResponse(updatedEvent);

    }

    private EventResponse toResponse(Event event) {

        Set<StudentResponse> students = event.getStudents()
                .stream()
                .map(student -> new StudentResponse(
                        student.getId(),
                        student.getNome(),
                        student.getDataNascimento(),
                        student.getTurma()))
                .collect(java.util.stream.Collectors.toSet());

        return new EventResponse(
                event.getId(),
                event.getTitulo(),
                event.getDescricao(),
                event.getData(),
                event.getHoraInicio(),
                event.getHoraFim(),
                event.getLocal(),
                event.getObservacoes(),
                event.getWhatsappUrl(),
                event.getBannerUrl(),
                event.getBannerMedia() != null ? event.getBannerMedia().getId() : null,
                event.getStatus(),
                event.getCreatedBy() != null ? event.getCreatedBy().getId() : null,
                event.getCreatedAt(),
                event.getUpdatedAt(),
                students,
                event.getParaTodos(),
                event.getTurmas());

    }

    public List<String> findAvailableTurmas() {

        return studentRepository.findDistinctTurmas()
                .stream()
                .sorted()
                .toList();
    }

    public List<EventResponse> findAll() {

        return eventRepository.findAllByOrderByDataAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public EventResponse findById(Long id) {

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado!"));

        return toResponse(event);
    }

    public void delete(Long id) {

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evento não encontrado!"));

        eventRepository.delete(event);

    }

    private Set<Student> findStudentsByIds(Set<Long> studentIds) {

        if (studentIds == null || studentIds.isEmpty()) {
            return new HashSet<>();
        }

        List<Student> students = studentRepository.findAllById(studentIds);

        if (students.size() != studentIds.size()) {
            throw new ResourceNotFoundException("Um ou mais alunos informados não foram encontrados!");
        }

        return new HashSet<>(students);
    }

    private void validateEventTimes(EventRequest request) {

        if (request.horaInicio() != null
                && request.horaFim() != null
                && !request.horaFim().isAfter(request.horaInicio())) {

            throw new IllegalArgumentException(
                    "A hora de término deve ser posterior à hora de início");
        }
    }

    private Media findBannerMediaById(Long bannerMediaId) {
        if (bannerMediaId == null) {
            return null;
        }

        return mediaRepository.findById(bannerMediaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Imagem do banner não encontrada!"));
    }

    private void validateEventBanner(EventRequest request) {
        if (request.bannerUrl() != null
                && !request.bannerUrl().isBlank()
                && request.bannerMediaId() != null) {

            throw new IllegalArgumentException(
                    "Informe apenas uma URL de banner ou uma imagem da biblioteca.");
        }
    }

    private Set<String> validateAndNormalizeTurmas(EventRequest request) {

        if (Boolean.TRUE.equals(request.paraTodos())) {
            return new HashSet<>();
        }

        if (request.turmas() == null || request.turmas().isEmpty()) {
            throw new IllegalArgumentException(
                    "Selecione pelo menos uma turma para o evento direcionado.");
        }

        Set<String> turmas = new HashSet<>();

        for (String turma : request.turmas()) {

            if (turma == null || turma.isBlank()) {
                throw new IllegalArgumentException(
                        "O nome da turma não pode estar vazio.");
            }

            String turmaNormalizada = turma.trim();

            if (turmaNormalizada.length() > 50) {
                throw new IllegalArgumentException(
                        "O nome da turma deve ter no máximo 50 caracteres.");
            }

            turmas.add(turmaNormalizada);
        }

        Set<String> turmasExistentes = studentRepository.findDistinctTurmas();

        if (!turmasExistentes.containsAll(turmas)) {
            throw new IllegalArgumentException(
                    "Uma ou mais turmas selecionadas não estão cadastradas.");
        }

        return turmas;
    }

}
