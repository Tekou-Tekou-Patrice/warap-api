package com.app.KwataJob.WebSocket;

import com.app.KwataJob.Entity.Conversation;
import com.app.KwataJob.Repository.ConversationRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.net.URI;

@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {
    private final ConversationRepo conversationRepo;
    private final UserRepo userRepo;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, Set<WebSocketSession>> rooms =
            new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        final String room = room(session);
        if (room == null) {
            close(session, CloseStatus.BAD_DATA);
            return;
        }
        rooms.computeIfAbsent(room, ignored -> ConcurrentHashMap.newKeySet())
                .add(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            final IncomingMessage incoming =
                    objectMapper.readValue(message.getPayload(), IncomingMessage.class);
            if (incoming.senderId() == null
                    || incoming.recipientId() == null
                    || incoming.productId() == null
                    || incoming.content() == null
                    || incoming.content().isBlank()
                    || !room(session).equals(incoming.productId().toString())) {
                sendError(session, "Message de chat invalide.");
                return;
            }

            final var sender = userRepo.findById(incoming.senderId());
            final var recipient = userRepo.findById(incoming.recipientId());
            if (sender.isEmpty() || recipient.isEmpty()) {
                sendError(session, "Utilisateur introuvable.");
                return;
            }

            final Conversation conversation = new Conversation();
            conversation.setExpediteur(sender.get());
            conversation.setDestinataire(recipient.get());
            conversation.setProduitId(incoming.productId());
            conversation.setContenu(incoming.content().trim());
            final Conversation saved = conversationRepo.save(conversation);

            final OutgoingMessage outgoing = new OutgoingMessage(
                    saved.getId(),
                    incoming.senderId(),
                    incoming.recipientId(),
                    incoming.productId(),
                    saved.getContenu(),
                    saved.getCreeLe()
            );
            final TextMessage response =
                    new TextMessage(objectMapper.writeValueAsString(outgoing));
            for (final WebSocketSession peer : rooms.getOrDefault(
                    room(session), Set.of())) {
                if (peer.isOpen()) {
                    peer.sendMessage(response);
                }
            }
        } catch (Exception error) {
            sendError(session, "Impossible d’envoyer le message.");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        final String room = room(session);
        if (room == null) return;
        final Set<WebSocketSession> peers = rooms.get(room);
        if (peers == null) return;
        peers.remove(session);
        if (peers.isEmpty()) rooms.remove(room);
    }

    private String room(WebSocketSession session) {
        final URI uri = session.getUri();
        if (uri == null || uri.getQuery() == null) return null;
        for (String parameter : uri.getQuery().split("&")) {
            if (parameter.startsWith("productId=")) {
                return parameter.substring("productId=".length());
            }
        }
        return null;
    }

    private void sendError(WebSocketSession session, String message) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(
                        objectMapper.writeValueAsString(new ErrorMessage(message))));
            }
        } catch (IOException ignored) {
            close(session, CloseStatus.SERVER_ERROR);
        }
    }

    private void close(WebSocketSession session, CloseStatus status) {
        try {
            session.close(status);
        } catch (IOException ignored) {
            // The session is already unavailable.
        }
    }

    public record IncomingMessage(
            @JsonProperty("senderId") UUID senderId,
            @JsonProperty("recipientId") UUID recipientId,
            @JsonProperty("productId") UUID productId,
            @JsonProperty("content") String content
    ) {
        @JsonCreator
        public IncomingMessage {}
    }

    public record OutgoingMessage(
            UUID id,
            UUID senderId,
            UUID recipientId,
            UUID productId,
            String content,
            LocalDateTime createdAt
    ) {}

    public record ErrorMessage(String error) {}
}
