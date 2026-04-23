package com.timelover.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName(value = "spot", autoResultMap = true)
public class Spot {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField(value = "couple_id")
    private Long coupleId;

    @TableField(value = "name")
    private String name;

    @TableField(value = "address")
    private String address;

    @TableField(value = "latitude")
    private BigDecimal latitude;

    @TableField(value = "longitude")
    private BigDecimal longitude;

    @TableField(value = "icon")
    private String icon;

    @TableField(value = "note")
    private String note;

    @TableField(value = "visited_at")
    private LocalDate visitedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(value = "deleted")
    private Integer deleted;
}
