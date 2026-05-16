package com.example.linkedin.user_service.services;

import com.example.linkedin.user_service.dto.LoginRequestDto;
import com.example.linkedin.user_service.dto.SignupRequestDto;
import com.example.linkedin.user_service.dto.UserDto;
import com.example.linkedin.user_service.entity.User;
import com.example.linkedin.user_service.event.UserCreatedEvent;
import com.example.linkedin.user_service.exception.BadRequestException;
import com.example.linkedin.user_service.exception.ResourceNotFoundException;
import com.example.linkedin.user_service.repository.UserRepository;
import com.example.linkedin.user_service.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final JwtService jwtService;
    private final KafkaTemplate<Long, UserCreatedEvent> userCreatedKafkaTemplate;

    public UserDto signUp(SignupRequestDto signupRequestDto) {

        boolean exists = userRepository.existsByEmail(signupRequestDto.getEmail());
        if(exists){
            throw new BadRequestException("User already exists. Cannot signup again.");
        }

        User user = modelMapper.map(signupRequestDto, User.class);
        user.setPassword(PasswordUtil.hashPassword(signupRequestDto.getPassword()));

        User savedUser = userRepository.save(user);

        UserCreatedEvent userCreatedEvent = UserCreatedEvent.builder()
                .userId(savedUser.getId())
                .name(savedUser.getName())
                .build();
        userCreatedKafkaTemplate.send("user-created-topic", savedUser.getId(), userCreatedEvent);

        return modelMapper.map(savedUser, UserDto.class);
    }

    public String login(LoginRequestDto loginRequestDto) {
        User user = userRepository.findByEmail(loginRequestDto.getEmail())
                .orElseThrow(()-> new ResourceNotFoundException("User not found with email: " + loginRequestDto.getEmail()));
        boolean isPasswordMatch = PasswordUtil.checkPassword(loginRequestDto.getPassword(), user.getPassword());
        if(!isPasswordMatch){
            throw new BadRequestException("Incorrect Password");
        }
        return jwtService.generateAccessToken(user);
    }
}
