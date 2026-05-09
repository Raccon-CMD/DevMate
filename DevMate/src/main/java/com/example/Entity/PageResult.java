package com.example.Entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor

public class PageResult<T> {
    private Integer total;
    private Integer page;
    private Integer size;
    private List<Conversation> resource;

}
