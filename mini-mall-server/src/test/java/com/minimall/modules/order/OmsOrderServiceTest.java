package com.minimall.modules.order;

import com.minimall.common.ErrorCode;
import com.minimall.common.exception.BusinessException;
import com.minimall.modules.order.entity.OmsOrder;
import com.minimall.modules.order.mapper.OmsOrderMapper;
import com.minimall.modules.order.service.OmsOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OmsOrderServiceTest {

    @Mock
    private OmsOrderMapper orderMapper;

    private OmsOrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OmsOrderService(null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(orderService, "baseMapper", orderMapper);
    }

    @Test
    @DisplayName("支付不存在的订单应抛出异常")
    void pay_orderNotFound_throwsException() {
        when(orderMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.pay(1L, 99L));

        assertEquals(ErrorCode.ORDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("支付他人订单应抛出异常")
    void pay_wrongUser_throwsException() {
        OmsOrder order = new OmsOrder();
        order.setUserId(2L);
        order.setStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.pay(1L, 1L));

        assertEquals(ErrorCode.ORDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("重复支付应抛出异常")
    void pay_duplicate_throwsException() {
        OmsOrder order = new OmsOrder();
        order.setUserId(1L);
        order.setStatus(1); // already paid
        when(orderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.pay(1L, 1L));

        assertEquals(ErrorCode.ORDER_STATUS_ERROR.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("取消已支付的订单应抛出异常")
    void cancel_alreadyPaid_throwsException() {
        OmsOrder order = new OmsOrder();
        order.setUserId(1L);
        order.setStatus(1); // paid
        when(orderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.cancel(1L, 1L));

        assertEquals(ErrorCode.ORDER_CANNOT_CANCEL.getCode(), ex.getCode());
    }
}
