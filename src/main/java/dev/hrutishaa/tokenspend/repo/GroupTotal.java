package dev.hrutishaa.tokenspend.repo;

import java.math.BigDecimal;

public interface GroupTotal {

    String getSliceKey();

    long getCallCount();

    BigDecimal getTotal();
}
