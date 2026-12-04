package reports;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface ReportRepository {
    List<PayStatement> payHistory(int employeeId) throws SQLException;
    List<PayTotal> monthlyPayByTitle(YearMonth month) throws SQLException;
    List<PayTotal> monthlyPayByDivision(YearMonth month) throws SQLException;
    List<NewHire> newHires(LocalDate start, LocalDate end) throws SQLException;
    List<TitleMember> employeesByTitle() throws SQLException;

    record PayStatement(LocalDate date, BigDecimal earnings, BigDecimal federalTax,
                        BigDecimal medicare, BigDecimal socialSecurity, BigDecimal stateTax,
                        BigDecimal retirement, BigDecimal healthCare) { }

    record PayTotal(String group, BigDecimal grossPay) { }

    record NewHire(String firstName, String lastName, String jobTitle, String division, LocalDate hireDate) { }

    record TitleMember(Integer titleId, String title, int employeeId, String firstName, String lastName) { }
}
