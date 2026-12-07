package br.com.kenzowebstudio.agenda_virtual.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import br.com.kenzowebstudio.agenda_virtual.dto.NotificationCountResponse;
import br.com.kenzowebstudio.agenda_virtual.dto.NotificationResponse;
import br.com.kenzowebstudio.agenda_virtual.model.User;
import br.com.kenzowebstudio.agenda_virtual.service.NotificationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/responsavel/notificacoes")
@Tag(name = "Notificacoes", description = "Gerenciamento das notificacoes do responsavel autenticado")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Listar notificações do responsável")
    public ResponseEntity<Page<NotificationResponse>> findAll(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "false") boolean somenteNaoLidas,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Parâmetros de paginação inválidos.");
        }

        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(
                notificationService.findAll(
                        user.getId(),
                        somenteNaoLidas,
                        pageable));
    }

    @GetMapping("/nao-lidas/count")
    @Operation(summary = "Contar notificações não lidas")
    public ResponseEntity<NotificationCountResponse> countUnread(
            @AuthenticationPrincipal User user) {

        return ResponseEntity.ok(
                notificationService.countUnread(user.getId()));
    }

    @PatchMapping("/{id}/ler")
    @Operation(summary = "Marcar notificação como lida")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        return ResponseEntity.ok(
                notificationService.markAsRead(id, user.getId()));
    }

    @PatchMapping("/ler-todas")
    @Operation(summary = "Marcar todas as notificações como lidas")
    public ResponseEntity<Void> markAllAsRead(
            @AuthenticationPrincipal User user) {

        notificationService.markAllAsRead(user.getId());

        return ResponseEntity.noContent().build();
    }
}
