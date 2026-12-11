package chez1s.assignment.util;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Calendar;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * UT-01 .. UT-05 – ParamUtil unit tests.
 */
@ExtendWith(MockitoExtension.class)
class ParamUtilTest {

    @Mock
    private HttpServletRequest request;

    @Nested
    @DisplayName("UT-01: getString")
    class GetString {

        @Test
        @DisplayName("trims valid string")
        void trimsValue() {
            when(request.getParameter("name")).thenReturn("  abc ");
            assertEquals("abc", ParamUtil.getString(request, "name"));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("null / empty / blank never returns null")
        void nullOrBlankReturnsEmpty(String raw) {
            when(request.getParameter("name")).thenReturn(raw);
            String result = ParamUtil.getString(request, "name");
            assertNotNull(result);
            assertEquals("", result);
        }
    }

    @Nested
    @DisplayName("UT-02 / UT-03 / UT-04: getInt")
    class GetInt {

        @ParameterizedTest
        @CsvSource({
                "123, 123",
                "-5, -5",
                "0, 0",
                "05, 5",
                "+5, 5",
                "2147483647, 2147483647",
                "-2147483648, -2147483648"
        })
        @DisplayName("parses valid integers including boundaries")
        void validInts(String input, int expected) {
            when(request.getParameter("n")).thenReturn(input);
            assertEquals(expected, ParamUtil.getInt(request, "n"));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"abc", "5.0", " 5", "2147483648", "-2147483649"})
        @DisplayName("invalid / overflow / whitespace returns 0 without exception")
        void invalidReturnsZero(String input) {
            when(request.getParameter("n")).thenReturn(input);
            assertEquals(0, ParamUtil.getInt(request, "n"));
        }
    }

    @Nested
    @DisplayName("UT-05: getDate")
    class GetDate {

        @Test
        @DisplayName("parses valid dd/MM/yyyy")
        void validDate() {
            when(request.getParameter("d")).thenReturn("10/12/2026");
            Date date = ParamUtil.getDate(request, "d", "dd/MM/yyyy");
            assertNotNull(date);
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            assertEquals(2026, cal.get(Calendar.YEAR));
            assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH));
            assertEquals(10, cal.get(Calendar.DAY_OF_MONTH));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"2026-12-10", "not-a-date"})
        @DisplayName("empty / wrong pattern returns null")
        void invalidDate(String input) {
            when(request.getParameter("d")).thenReturn(input);
            assertNull(ParamUtil.getDate(request, "d", "dd/MM/yyyy"));
        }
    }
}
