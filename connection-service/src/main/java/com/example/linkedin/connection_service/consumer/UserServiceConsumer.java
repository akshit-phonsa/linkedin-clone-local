package com.example.linkedin.connection_service.consumer;

import com.example.linkedin.connection_service.entity.Person;
import com.example.linkedin.user_service.event.UserCreatedEvent;
import com.example.linkedin.connection_service.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceConsumer {

    private final PersonRepository personRepository;

    @KafkaListener(topics = "user-created-topic")
    public void handleUserCreated(UserCreatedEvent userCreatedEvent) {
        log.info("handleUserCreated: {}", userCreatedEvent);

        personRepository.findByUserId(userCreatedEvent.getUserId()).ifPresentOrElse(
                existing -> log.info("Person node already exists for userId: {}", userCreatedEvent.getUserId()),
                () -> {
                    Person person = new Person();
                    person.setUserId(userCreatedEvent.getUserId());
                    person.setName(userCreatedEvent.getName());
                    personRepository.save(person);
                    log.info("Created Person node for userId: {}", userCreatedEvent.getUserId());
                }
        );
    }
}
