package com.mycompany.myapp.domain;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.time.chrono.ChronoZonedDateTime;
import java.util.Comparator;

public class AssertUtils {

    public static Comparator<ZonedDateTime> zonedDateTimeSameInstant = Comparator.nullsFirst(ChronoZonedDateTime.timeLineOrder());

    public static Comparator<BigDecimal> bigDecimalCompareTo = Comparator.nullsFirst(BigDecimal::compareTo);
}
