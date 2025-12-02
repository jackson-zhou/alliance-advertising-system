package com.lwz.ads.util;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author liweizhou 2024/6/24
 */
public class ArrayUtil {
    
    public static List<Long> toList(Long[] idArray) {
        return Optional.ofNullable(idArray).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null);
    }
    
}
