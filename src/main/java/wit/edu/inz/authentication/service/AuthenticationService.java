
package wit.edu.inz.authentication.service;

import api.model.AuthenticationRequest;
import api.model.AuthenticationResponse;
import api.model.RegisterRequest;
import api.model.WorkerCreateRequest;
import wit.edu.inz.authentication.jwt.JwtService;
import wit.edu.inz.exception.UserAlreadyExistsException;
import wit.edu.inz.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import wit.edu.inz.role.entity.Role;
import wit.edu.inz.user.entity.User;
import wit.edu.inz.user.mapper.UserApiMapper;
import wit.edu.inz.user.repository.UserRepository;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final UserApiMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthenticationResponse register(RegisterRequest request) {

        validateRegisterRequest(request);

        request.setFirstName(request.getFirstName().trim());
        request.setLastName(request.getLastName().trim());
        request.setUsername(request.getUsername().trim());
        request.setEmail(request.getEmail().trim());
        request.setAddressLine(request.getAddressLine().trim());

        if (request.getAddressLine2() != null) {
            request.setAddressLine2(
                    request.getAddressLine2().trim()
            );
        }

        validateUniqueCredentials(
                request.getUsername(),
                request.getEmail()
        );

        User user = userMapper.mapToEntity(request);

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setRole(Role.USER);
        user.setEnabled(true);
        user.setActive(true);

        user = userRepository.save(user);

        return createAuthenticationResponse(user);
    }

    public AuthenticationResponse login(AuthenticationRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Login data must be provided."
            );
        }

        validateRequiredField(
                request.getUsername(), "Username"
        );

        validateRequiredField(
                request.getPassword(), "Password"
        );

        String username = request.getUsername().trim();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        username,
                        request.getPassword()
                )
        );

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User with username '" + username
                                        + "' doesn't exist."
                        )
                );

        return createAuthenticationResponse(user);
    }

    public AuthenticationResponse createWorker(
            WorkerCreateRequest request) {

        validateWorkerRequest(request);

        request.setFirstName(request.getFirstName().trim());
        request.setLastName(request.getLastName().trim());
        request.setUsername(request.getUsername().trim());
        request.setEmail(request.getEmail().trim());

        validateUniqueCredentials(
                request.getUsername(),
                request.getEmail()
        );

        User worker = userMapper.mapWorkerToEntity(request);

        worker.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        worker.setRole(Role.WORKER);
        worker.setEnabled(true);
        worker.setActive(true);

        worker = userRepository.save(worker);

        return createAuthenticationResponse(worker);
    }

    private void validateRegisterRequest(RegisterRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Registration data must be provided."
            );
        }

        validateAccountFields(
                request.getFirstName(),
                request.getLastName(),
                request.getUsername(),
                request.getEmail(),
                request.getPassword()
        );

        validateRequiredField(
                request.getAddressLine(), "Address line"
        );

        validatePositiveNumber(
                request.getBuildingNr(), "Building number"
        );

        validatePositiveNumber(
                request.getApartmentNr(), "Apartment number"
        );
    }

    private void validateWorkerRequest(WorkerCreateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Worker account data must be provided."
            );
        }

        validateAccountFields(
                request.getFirstName(),
                request.getLastName(),
                request.getUsername(),
                request.getEmail(),
                request.getPassword()
        );
    }

    private void validateAccountFields(
            String firstName,
            String lastName,
            String username,
            String email,
            String password) {

        validateRequiredField(firstName, "First name");
        validateRequiredField(lastName, "Last name");
        validateRequiredField(username, "Username");
        validateRequiredField(email, "Email");
        validateRequiredField(password, "Password");

        validateEmail(email);
    }

    private void validateRequiredField(
            String value,
            String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be empty."
            );
        }
    }

    private void validatePositiveNumber(
            Integer value,
            String fieldName) {

        if (value == null || value <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive integer."
            );
        }
    }

    private void validateEmail(String email) {

        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Invalid email address format."
            );
        }
    }

    private void validateUniqueCredentials(
            String username,
            String email) {

        if (userRepository.existsByUsername(username)) {
            throw new UserAlreadyExistsException(
                    "Username already exists."
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException(
                    "Email already exists."
            );
        }
    }

    private AuthenticationResponse createAuthenticationResponse(
            User user) {

        AuthenticationResponse response =
                new AuthenticationResponse();

        response.setToken(jwtService.generateToken(user));

        return response;
    }
}
