package com.timelover.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("moment")
public class Moment {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long coupleId;
    private String authorOpenid;
    private String content;

    /**
     * 图片URL，多个用逗号分隔，或者存储JSON数组字符串
     */
    private String images;

    private String location;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}