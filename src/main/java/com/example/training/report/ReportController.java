package com.example.training.report;

import com.example.training.user.UserService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/manage/reports")
public class ReportController {

    private final ReportService reportService;
    private final UserService userService;

    public ReportController(ReportService reportService, UserService userService) {
        this.reportService = reportService;
        this.userService = userService;
    }

    @GetMapping
    public String index(@RequestParam(defaultValue = "courses") String tab,
                        @RequestParam(required = false) String department, Model model) {
        model.addAttribute("tab", "employees".equals(tab) ? "employees" : "courses");
        model.addAttribute("department", department);
        model.addAttribute("departments", userService.departments());
        model.addAttribute("summary", reportService.summary(department));
        model.addAttribute("courseRows", reportService.byCourse(department));
        model.addAttribute("employeeRows", reportService.byEmployee(department));
        return "manage/reports/index";
    }

    @GetMapping("/courses.csv")
    public ResponseEntity<byte[]> coursesCsv(@RequestParam(required = false) String department) {
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.CourseRow r : reportService.byCourse(department)) {
            rows.add(List.of(r.title(), r.assigned(), r.completed(), r.failed(), r.overdue(),
                    r.completionPercent(), nullable(r.avgScore()), r.avgRating(), r.ratingCount()));
        }
        byte[] csv = CsvWriter.write(List.of("Курс", "Назначено", "Пройдено", "Не пройдено", "Просрочено",
                "Завершение, %", "Средний балл, %", "Средняя оценка", "Отзывов"), rows);
        return csvResponse("report-courses.csv", csv);
    }

    @GetMapping("/employees.csv")
    public ResponseEntity<byte[]> employeesCsv(@RequestParam(required = false) String department) {
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.EmployeeRow r : reportService.byEmployee(department)) {
            rows.add(List.of(r.fullName(), nullable(r.department()), r.assigned(), r.completed(), r.overdue(),
                    nullable(r.avgScore())));
        }
        byte[] csv = CsvWriter.write(List.of("Сотрудник", "Подразделение", "Назначено", "Пройдено", "Просрочено",
                "Средний балл, %"), rows);
        return csvResponse("report-employees.csv", csv);
    }

    private static Object nullable(Object value) {
        return value == null ? "" : value;
    }

    private static ResponseEntity<byte[]> csvResponse(String filename, byte[] body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(body);
    }
}
