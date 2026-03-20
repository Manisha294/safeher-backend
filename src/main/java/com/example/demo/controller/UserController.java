package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.SmsService;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private SmsService smsService;

    // GET ALL USERS
    @GetMapping
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // REGISTER
    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addUser(
            @RequestBody Map<String, String> body) {

        Map<String, Object> response = new HashMap<>();
        String phone = body.get("phone");

        if (userService.phoneExists(phone)) {
            response.put("success", false);
            response.put("message",
                "Phone number already registered.");
            return ResponseEntity.badRequest().body(response);
        }

        User user = new User();
        user.setName(body.get("name"));
        user.setPhone(phone);
        user.setEmail(body.getOrDefault("email", ""));
        user.setPassword(body.getOrDefault("password", ""));
        user.setEmergencyContact(
            body.getOrDefault("emergencyContact", ""));

        User saved = userRepository.save(user);

        smsService.sendSms(phone,
            "Welcome to SafeHer, " + saved.getName()
            + "! Your account is created. Stay safe!");

        response.put("success", true);
        response.put("message", "Registration successful!");
        response.put("userId", saved.getId());
        response.put("name", saved.getName());
        return ResponseEntity.ok(response);
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> body) {

        Map<String, Object> response = new HashMap<>();
        String phone = body.get("phone");
        String password = body.get("password");

        Optional<User> found = userService.getUserByPhone(phone);

        if (found.isPresent()) {
            User user = found.get();

            if (!user.getPassword().equals(password)) {
                response.put("success", false);
                response.put("message", "Incorrect password.");
                return ResponseEntity.status(401).body(response);
            }

            response.put("success", true);
            response.put("message", "Login successful!");
            response.put("userId", user.getId());
            response.put("name", user.getName());
            response.put("phone", user.getPhone());
            response.put("emergencyContact",
                user.getEmergencyContact());
            return ResponseEntity.ok(response);
        }

        response.put("success", false);
        response.put("message", "Phone not registered.");
        return ResponseEntity.status(404).body(response);
    }

    // SEND OTP
    @PostMapping("/send-otp")
    public ResponseEntity<Map<String, Object>> sendOtp(
            @RequestBody Map<String, String> body) {

        Map<String, Object> response = new HashMap<>();
        String phone = body.get("phone");

        Optional<User> found = userService.getUserByPhone(phone);
        if (!found.isPresent()) {
            response.put("success", false);
            response.put("message", "Phone not registered.");
            return ResponseEntity.status(404).body(response);
        }

        // Use Twilio Verify — only phone needed
        boolean sent = smsService.sendOtp(phone);

        if (sent) {
            response.put("success", true);
            response.put("message", "OTP sent to " + phone);
        } else {
            response.put("success", false);
            response.put("message", "Failed to send OTP.");
        }
        return ResponseEntity.ok(response);
    }

    // VERIFY OTP
    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(
            @RequestBody Map<String, String> body) {

        Map<String, Object> response = new HashMap<>();
        String phone = body.get("phone");
        String otp = body.get("otp");

        Optional<User> found = userService.getUserByPhone(phone);
        if (!found.isPresent()) {
            response.put("success", false);
            response.put("message", "Phone not registered.");
            return ResponseEntity.status(404).body(response);
        }

        // Verify using Twilio Verify
        boolean verified = smsService.verifyOtp(phone, otp);

        if (verified) {
            User user = found.get();
            response.put("success", true);
            response.put("message", "OTP verified!");
            response.put("userId", user.getId());
            response.put("name", user.getName());
            response.put("phone", user.getPhone());
            response.put("emergencyContact",
                user.getEmergencyContact());
            return ResponseEntity.ok(response);
        }

        response.put("success", false);
        response.put("message", "Invalid OTP. Try again.");
        return ResponseEntity.status(400).body(response);
    }

    // FORGOT PASSWORD
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @RequestBody Map<String, String> body) {

        Map<String, Object> response = new HashMap<>();
        String phone = body.get("phone");

        Optional<User> found = userService.getUserByPhone(phone);
        if (!found.isPresent()) {
            response.put("success", false);
            response.put("message", "Phone not registered.");
            return ResponseEntity.status(404).body(response);
        }

        // Use Twilio Verify — only phone needed
        boolean sent = smsService.sendOtp(phone);

        if (sent) {
            response.put("success", true);
            response.put("message", "OTP sent for password reset.");
        } else {
            response.put("success", false);
            response.put("message", "Failed to send OTP.");
        }
        return ResponseEntity.ok(response);
    }

    // RESET PASSWORD
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @RequestBody Map<String, String> body) {

        Map<String, Object> response = new HashMap<>();
        String phone = body.get("phone");
        String otp = body.get("otp");
        String newPassword = body.get("newPassword");

        Optional<User> found = userService.getUserByPhone(phone);
        if (!found.isPresent()) {
            response.put("success", false);
            response.put("message", "Phone not registered.");
            return ResponseEntity.status(404).body(response);
        }

        // Verify OTP using Twilio Verify
        boolean verified = smsService.verifyOtp(phone, otp);

        if (!verified) {
            response.put("success", false);
            response.put("message", "Invalid OTP.");
            return ResponseEntity.status(400).body(response);
        }

        User user = found.get();
        user.setPassword(newPassword);
        userRepository.save(user);

        response.put("success", true);
        response.put("message", "Password reset successful!");
        return ResponseEntity.ok(response);
    }

    // SOS ALERT
    @GetMapping("/sos")
    public ResponseEntity<Map<String, Object>> sendSOS(
            @RequestParam Long id,
            @RequestParam double lat,
            @RequestParam double lon) {

        Map<String, Object> response = new HashMap<>();
        Optional<User> found = userRepository.findById(id);

        if (found.isPresent()) {
            User user = found.get();
            user.setLatitude(lat);
            user.setLongitude(lon);
            user.setLastSosTime(LocalDateTime.now());
            userRepository.save(user);

            String mapLink = "https://maps.google.com/?q="
                    + lat + "," + lon;

         // SMS to emergency contact
            String emergency = user.getEmergencyContact();
            if (emergency != null && !emergency.isEmpty()) {
                smsService.sendSosAlert(
                    emergency,
                    user.getName(),
                    lat,
                    lon
                ); 
            }

            // SMS to nearby users within 1km
            List<User> allUsers = userRepository.findAll();
            int notifiedCount = 0;

            for (User nearby : allUsers) {
                if (nearby.getId().equals(id)) continue;
                if (nearby.getLatitude() == 0
                        && nearby.getLongitude() == 0) continue;

                double distance = calculateDistance(
                    lat, lon,
                    nearby.getLatitude(),
                    nearby.getLongitude());

                if (distance <= 0.5) {
                    smsService.sendSms(nearby.getPhone(),
                        "URGENT: Someone nearby needs help! "
                        + user.getName()
                        + " triggered SOS. Location: "
                        + mapLink
                        + " Please help if you can!");
                    notifiedCount++;
                }
            }

            response.put("success", true);
            response.put("message", "SOS sent!");
            response.put("name", user.getName());
            response.put("emergencyContact", emergency);
            response.put("nearbyNotified", notifiedCount);
            response.put("latitude", lat);
            response.put("longitude", lon);
            response.put("time",
                user.getLastSosTime().toString());
            return ResponseEntity.ok(response);
        }

        response.put("success", false);
        response.put("message", "User not found.");
        return ResponseEntity.status(404).body(response);
    }

    // NEARBY HELPERS
    @GetMapping("/nearby")
    public ResponseEntity<List<Map<String, Object>>>
            findNearbyUsers(
            @RequestParam double lat,
            @RequestParam double lon) {

        List<User> allUsers = userRepository.findAll();
        List<Map<String, Object>> nearbyUsers = new ArrayList<>();

        for (User user : allUsers) {
            if (user.getLatitude() == 0
                    && user.getLongitude() == 0) continue;

            double distance = calculateDistance(
                lat, lon,
                user.getLatitude(),
                user.getLongitude());

            if (distance <= 1.0) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", user.getId());
                map.put("name", user.getName());
                map.put("phone", user.getPhone());
                map.put("latitude", user.getLatitude());
                map.put("longitude", user.getLongitude());
                map.put("distance",
                    String.format("%.1f km", distance));
                nearbyUsers.add(map);
            }
        }

        nearbyUsers.sort(Comparator.comparingDouble(
            u -> Double.parseDouble(
                ((String) u.get("distance"))
                .replace(" km", ""))));

        return ResponseEntity.ok(nearbyUsers);
    }

    // HAVERSINE DISTANCE
    private double calculateDistance(
            double lat1, double lon1,
            double lat2, double lon2) {

        final double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(
                Math.sqrt(a), Math.sqrt(1 - a));
    }
}