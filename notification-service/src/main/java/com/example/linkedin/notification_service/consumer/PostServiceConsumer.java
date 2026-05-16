package com.example.linkedin.notification_service.consumer;

import com.example.linkedin.notification_service.clients.ConnectionsClient;
import com.example.linkedin.notification_service.dto.PersonDto;
import com.example.linkedin.notification_service.entity.Notification;
import com.example.linkedin.notification_service.repository.NotificationRepository;
import com.example.linkedin.notification_service.service.SendNotification;
import com.example.linkedin.posts_service.event.PostCreatedEvent;
import com.example.linkedin.posts_service.event.PostLikeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostServiceConsumer {

    private final ConnectionsClient connectionsClient;
    private final SendNotification sendNotification;

    @KafkaListener(topics = "post-created-topic")
    public void handlePostCreated(PostCreatedEvent postCreatedEvent){
        log.info("Sending Notification: handlePostCreated: {}",postCreatedEvent);
        List<PersonDto> connections = connectionsClient.getFirstConnections(postCreatedEvent.getCreatorId());

        for(PersonDto connection: connections){
            sendNotification.send(connection.getUserId(), "Your connection " + postCreatedEvent.getCreatorId() + " has created" +
                    " a post, check it out");
        }
    }

    @KafkaListener(topics = "post-liked-topic")
    public void handlePostLiked(PostLikeEvent postLikeEvent){
        log.info("Sending Notification: handlePostLiked: {}",postLikeEvent);
        String message = String.format("Your post %d has been liked by %d", postLikeEvent.getPostId(), postLikeEvent.getLikedByUserId());

        sendNotification.send(postLikeEvent.getCreatorId(), message);
    }
}
