package com.timelover.controller;

import com.timelover.entity.Spot;
import com.timelover.entity.User;
import com.timelover.mapper.UserMapper;
import com.timelover.service.SpotService;
import com.timelover.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

@RestController
@RequestMapping("/api/spots")
@RequiredArgsConstructor
public class SpotController {

    private final SpotService spotService;
    private final UserMapper userMapper;
    private final JwtUtils jwtUtils;
    private final HttpServletRequest request;  // 注入当前请求对象

    /**
     * 从 JWT Token 中获取当前登录用户的情侣 ID
     */
    private Long getCurrentCoupleId() {
        // 1. 从请求头中提取 Token 并解析 openid
        String token = jwtUtils.getTokenFromRequest(request);
        if (token == null) {
            throw new RuntimeException("未登录或Token缺失");
        }
        String openid = jwtUtils.getOpenidFromToken(token);
        if (openid == null) {
            throw new RuntimeException("Token无效，无法获取用户标识");
        }

        // 2. 根据 openid 查询用户
        User user = userMapper.selectByOpenid(openid);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (user.getCoupleId() == null) {
            throw new RuntimeException("您还未绑定情侣关系");
        }
        return user.getCoupleId();
    }

    @PostMapping
    public ResponseEntity<Spot> addSpot(@RequestBody @Valid Spot spot) {
        spot.setCoupleId(getCurrentCoupleId());
        Spot saved = spotService.addSpot(spot);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @DeleteMapping("/{spotId}")
    public ResponseEntity<Void> deleteSpot(@PathVariable @NotNull Long spotId) {
        boolean success = spotService.deleteSpot(spotId, getCurrentCoupleId());
        return success ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @PutMapping("/{spotId}")
    public ResponseEntity<Spot> updateSpot(@PathVariable @NotNull Long spotId,
                                           @RequestBody Spot spot) {
        spot.setId(spotId);
        Spot updated = spotService.updateSpot(spot, getCurrentCoupleId());
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{spotId}")
    public ResponseEntity<Spot> getSpot(@PathVariable @NotNull Long spotId) {
        Spot spot = spotService.getSpotById(spotId, getCurrentCoupleId());
        return ResponseEntity.ok(spot);
    }

    @GetMapping
    public ResponseEntity<List<Spot>> listSpots() {
        List<Spot> spots = spotService.listSpotsByCoupleId(getCurrentCoupleId());
        return ResponseEntity.ok(spots);
    }
}