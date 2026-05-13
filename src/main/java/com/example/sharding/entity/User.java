package com.example.sharding.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_user")
public class User {

    @TableId
    private Long userId;

    private String username;

    private String email;

    /**
     * 手机号（加密存储 + 查询脱敏：MASK_FROM_X_TO_Y 显示 138****1234）
     */
    private String phone;

    /**
     * 地址（加密存储）
     */
    private String address;

    /**
     * 身份证号（加密存储 + 查询脱敏：保留首尾各 4 位）
     */
    private String idCard;

    /**
     * 银行卡号（加密存储 + 查询脱敏：仅显示后 4 位）
     */
    private String bankCard;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
