package com.minimall.common;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // 通用
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或Token已过期"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    RATE_LIMIT(429, "请求过于频繁，请稍后再试"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // 用户 1xxx
    USERNAME_EXISTS(1001, "用户名已存在"),
    USER_NOT_FOUND(1002, "用户不存在"),
    PASSWORD_ERROR(1003, "密码错误"),
    ACCOUNT_DISABLED(1004, "账号已被禁用"),
    CAPTCHA_ERROR(1005, "验证码错误"),

    // 商品 2xxx
    PRODUCT_NOT_FOUND(2001, "商品不存在"),
    PRODUCT_OFF_SHELF(2002, "商品已下架"),
    STOCK_NOT_ENOUGH(2003, "库存不足"),
    CATEGORY_NOT_FOUND(2004, "分类不存在"),

    // 订单 3xxx
    ORDER_NOT_FOUND(3001, "订单不存在"),
    ORDER_CANNOT_CANCEL(3002, "订单无法取消"),
    ORDER_STATUS_ERROR(3003, "订单状态异常"),

    // 秒杀 4xxx
    SECKILL_NOT_STARTED(4001, "秒杀未开始"),
    SECKILL_ENDED(4002, "秒杀已结束"),
    SECKILL_STOCK_EMPTY(4003, "秒杀库存已空"),
    SECKILL_REPEATED(4004, "您已参与该秒杀"),

    // 购物车 6xxx
    CART_ITEM_NOT_FOUND(6001, "购物车项不存在"),

    // 优惠券 5xxx
    COUPON_NOT_FOUND(5001, "优惠券不存在"),
    COUPON_EXHAUSTED(5002, "优惠券已领完"),
    COUPON_EXPIRED(5003, "优惠券已过期"),
    COUPON_ALREADY_RECEIVED(5004, "已领取过该优惠券"),
    COUPON_MIN_AMOUNT(5005, "未达到最低消费金额");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
