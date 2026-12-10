package com.lzq.travel.service;

import com.lzq.travel.mapper.CartItemMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CartMapperHolder {
    @Autowired public CartItemMapper cartMapper;
}
