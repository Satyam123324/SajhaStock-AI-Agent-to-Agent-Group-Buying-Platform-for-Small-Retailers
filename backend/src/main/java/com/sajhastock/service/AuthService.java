package com.sajhastock.service;

import com.sajhastock.dto.AuthDtos.*;
import com.sajhastock.entity.Shop;
import com.sajhastock.entity.User;
import com.sajhastock.entity.Wholesaler;
import com.sajhastock.enums.Role;
import com.sajhastock.repository.ShopRepository;
import com.sajhastock.repository.UserRepository;
import com.sajhastock.repository.WholesalerRepository;
import com.sajhastock.security.JwtService;
import com.sajhastock.util.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration and login. On registration a SHOP_OWNER gets a linked Shop and a WHOLESALER
 * gets a linked Wholesaler, so the rest of the platform can resolve the business immediately.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final WholesalerRepository wholesalerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TrustScoreService trustScoreService;

    public AuthService(UserRepository userRepository, ShopRepository shopRepository,
                       WholesalerRepository wholesalerRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, TrustScoreService trustScoreService) {
        this.userRepository = userRepository;
        this.shopRepository = shopRepository;
        this.wholesalerRepository = wholesalerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.trustScoreService = trustScoreService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email().toLowerCase())) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user = new User(
                req.email().toLowerCase(),
                passwordEncoder.encode(req.password()),
                req.fullName(),
                req.role());
        user.setPhone(req.phone());
        user = userRepository.save(user);

        if (req.role() == Role.SHOP_OWNER) {
            if (req.shopName() == null || req.shopName().isBlank()) {
                throw ApiException.badRequest("shopName is required for shop owners");
            }
            Shop shop = new Shop(user, req.shopName(),
                    req.latitude() != null ? req.latitude() : 0,
                    req.longitude() != null ? req.longitude() : 0);
            shop.setCity(req.city());
            shop.setAddress(req.address());
            shop.setPincode(req.pincode());
            shop.setInterests(req.interests());
            shop = shopRepository.save(shop);
            trustScoreService.recordEvent(shop, 0, "Shop registered — starting on probation");
        } else if (req.role() == Role.WHOLESALER) {
            String bizName = req.businessName() != null ? req.businessName() : req.shopName();
            if (bizName == null || bizName.isBlank()) {
                throw ApiException.badRequest("businessName is required for wholesalers");
            }
            Wholesaler w = new Wholesaler(user, bizName,
                    req.latitude() != null ? req.latitude() : 0,
                    req.longitude() != null ? req.longitude() : 0);
            w.setCity(req.city());
            wholesalerRepository.save(w);
        }

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.email().toLowerCase())
                .orElseThrow(() -> new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Invalid email or password");
        }
        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserDto currentUser(User user) {
        return toUserDto(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, jwtService.getExpirationMs(), toUserDto(user));
    }

    private UserDto toUserDto(User user) {
        Long shopId = shopRepository.findByOwnerId(user.getId()).map(Shop::getId).orElse(null);
        Long wholesalerId = wholesalerRepository.findByOwnerId(user.getId())
                .map(Wholesaler::getId).orElse(null);
        return new UserDto(user.getId(), user.getEmail(), user.getFullName(),
                user.getPhone(), user.getRole(), shopId, wholesalerId);
    }
}
