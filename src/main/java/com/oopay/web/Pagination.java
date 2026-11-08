package com.oopay.web;

import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

@Component("pagination")
public class Pagination {
  public List<Integer> numbers(int total, int current) {
    int count = Math.max(1, total);
    int start = Math.max(0, Math.min(current - 4, count - 10));
    return IntStream.range(start, Math.min(count, start + 10)).boxed().toList();
  }
}
