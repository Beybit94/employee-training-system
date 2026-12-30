package com.example.training.demo;

import com.example.training.assignment.AssignForm;
import com.example.training.assignment.Assignment;
import com.example.training.assignment.AssignmentService;
import com.example.training.course.Course;
import com.example.training.course.CourseForm;
import com.example.training.course.CourseRepository;
import com.example.training.course.CourseService;
import com.example.training.course.Lesson;
import com.example.training.course.LessonForm;
import com.example.training.feedback.FeedbackService;
import com.example.training.testing.AnswerOption;
import com.example.training.testing.AttemptService;
import com.example.training.testing.Question;
import com.example.training.testing.QuestionForm;
import com.example.training.testing.QuestionType;
import com.example.training.testing.QuizService;
import com.example.training.user.Role;
import com.example.training.user.User;
import com.example.training.user.UserRepository;
import com.example.training.user.UserService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Демонстрационное наполнение: пользователи всех ролей, курсы с тестами и назначения в разных статусах.
 * Работает только на системе без курсов и только при app.demo-data.enabled=true.
 * Данные создаются через доменные сервисы, поэтому проходят те же проверки, что и действия пользователей.
 */
@Component
@Order(2)
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final boolean enabled;
    private final String password;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final CourseService courseService;
    private final QuizService quizService;
    private final AssignmentService assignmentService;
    private final AttemptService attemptService;
    private final FeedbackService feedbackService;
    private final TransactionTemplate tx;

    public DemoDataLoader(@Value("${app.demo-data.enabled:true}") boolean enabled,
                          @Value("${app.demo-data.password}") String password,
                          CourseRepository courseRepository, UserRepository userRepository, UserService userService,
                          CourseService courseService, QuizService quizService, AssignmentService assignmentService,
                          AttemptService attemptService, FeedbackService feedbackService, TransactionTemplate tx) {
        this.enabled = enabled;
        this.password = password;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.courseService = courseService;
        this.quizService = quizService;
        this.assignmentService = assignmentService;
        this.attemptService = attemptService;
        this.feedbackService = feedbackService;
        this.tx = tx;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled || courseRepository.count() > 0) {
            return;
        }
        tx.executeWithoutResult(status -> load());
        log.info("Загружены демо-данные (пароль демо-пользователей задан в app.demo-data.password)");
    }

    private void load() {
        User manager = user("manager@company.local", "Ольга Смирнова", "HR", "Менеджер по обучению", Role.MANAGER);
        User ivanov = user("ivanov@company.local", "Иван Иванов", "Продажи", "Менеджер по продажам", Role.EMPLOYEE);
        User petrova = user("petrova@company.local", "Анна Петрова", "Продажи", "Старший менеджер по продажам", Role.EMPLOYEE);
        User sidorov = user("sidorov@company.local", "Сергей Сидоров", "Разработка", "Java-разработчик", Role.EMPLOYEE);
        User kuznetsova = user("kuznetsova@company.local", "Мария Кузнецова", "Разработка", "Инженер по тестированию", Role.EMPLOYEE);
        User popov = user("popov@company.local", "Дмитрий Попов", "Поддержка", "Специалист поддержки", Role.EMPLOYEE);
        User volkova = user("volkova@company.local", "Елена Волкова", "Поддержка", "Руководитель группы поддержки", Role.EMPLOYEE);
        User morozov = user("morozov@company.local", "Алексей Морозов", "Бухгалтерия", "Бухгалтер", Role.EMPLOYEE);

        Course security = securityCourse(manager);
        Course service = serviceCourse(manager);
        Course onboarding = onboardingCourse(manager);
        draftCourse(manager);

        // Информационная безопасность — всем сотрудникам продаж и разработки + отдельным людям
        assign(manager, security, 21, ivanov, petrova, sidorov, kuznetsova, popov);
        assign(manager, service, 14, ivanov, petrova, volkova);
        assign(manager, onboarding, 10, ivanov, sidorov, popov, morozov);

        // Иван: ИБ пройден на 100%, онбординг пройден, сервис в процессе
        pass(ivanov, security, 5);
        pass(ivanov, onboarding, 3);
        studyLessons(ivanov, service, 1);
        feedback(ivanov, security, 5, "Понятно и по делу, особенно примеры фишинговых писем.");

        // Анна: ИБ не пройден (исчерпаны попытки), сервис просрочен
        fail(petrova, security, 3, 2, 3);
        overdue(petrova, service, 3);
        feedback(petrova, security, 3, "Тест сложнее, чем материалы. Хотелось бы больше примеров.");

        // Сергей: ИБ — одна неудачная попытка, ещё есть шансы; онбординг пройден
        studyLessons(sidorov, security, 3);
        submit(sidorov, security, 3);
        pass(sidorov, onboarding, 2);

        // Мария: ИБ пройден на 80%, комментарий менеджера
        pass(kuznetsova, security, 4);
        feedback(kuznetsova, security, 4, "Хороший курс, полезно освежить правила.");
        find(kuznetsova, security).setManagerComment("Мария, отличный результат! Обратите внимание на вопрос про "
                + "передачу данных по телефону — в реальных ситуациях это самая частая ошибка.");

        // Дмитрий: ИБ назначен, онбординг начат и просрочен
        studyLessons(popov, onboarding, 1);
        overdue(popov, onboarding, 5);

        // Елена: стандарты сервиса пройдены
        pass(volkova, service, 3);
        feedback(volkova, service, 4, "Полезные скрипты для сложных клиентов.");
    }

    // ---------- Курсы ----------

    private Course securityCourse(User author) {
        Course c = course(author, "Информационная безопасность для сотрудников",
                "Обязательный курс для всех сотрудников. Разбираем, как защищать учётные записи, распознавать "
                        + "фишинг и безопасно работать с данными компании и клиентов. Длительность — около 40 минут.");
        lesson(c, "Пароли и учётные записи", """
                Пароль — первая линия защиты. Требования компании:

                • длина не меньше 12 символов; лучше использовать фразу из нескольких слов;
                • отдельный пароль для каждого сервиса — повторное использование опасно: утечка одного сайта открывает все;
                • храните пароли в менеджере паролей, а не в заметках или на стикерах;
                • включайте двухфакторную аутентификацию везде, где она доступна.

                Никогда не сообщайте пароль коллегам, руководителю или «службе поддержки» — ИТ-отдел никогда его не спрашивает.""", null);
        lesson(c, "Фишинг и социальная инженерия", """
                Фишинг — письма и сообщения, которые выдают себя за доверенный источник, чтобы получить данные или заставить открыть вредоносный файл.

                Признаки фишинга:
                • срочность и давление («аккаунт будет заблокирован через час»);
                • адрес отправителя похож на настоящий, но отличается одной-двумя буквами;
                • ссылка ведёт не на тот домен, что указан в тексте;
                • неожиданные вложения, особенно архивы и документы с макросами.

                Что делать: не переходить по ссылке, не открывать вложение и переслать письмо на security@company.local.""",
                "https://www.cisa.gov/secure-our-world/recognize-and-report-phishing");
        lesson(c, "Работа с данными", """
                Персональные данные клиентов и коммерческая информация — конфиденциальны.

                • Передавайте файлы только через корпоративные сервисы, не через личную почту и мессенджеры.
                • Блокируйте компьютер (Win+L / Ctrl+Cmd+Q), даже если отходите на минуту.
                • Не обсуждайте данные клиентов по телефону с людьми, личность которых не подтверждена.
                • Об утере ноутбука или телефона сообщайте в ИТ-отдел немедленно.""", null);
        question(c, "Какой пароль соответствует требованиям компании?", QuestionType.SINGLE,
                "Qwerty123", false, "Дата рождения и имя", false, "лиса-читает-книгу-у-окна", true, "Тот же, что и от личной почты", false);
        question(c, "Какие признаки указывают на фишинговое письмо?", QuestionType.MULTIPLE,
                "Требование срочно перейти по ссылке", true, "Адрес отправителя с опечаткой в домене", true,
                "Письмо от коллеги с повесткой планёрки", false, "Неожиданный архив во вложении", true);
        question(c, "Сотрудник «ИТ-поддержки» звонит и просит назвать пароль. Ваши действия?", QuestionType.SINGLE,
                "Назвать пароль — это же ИТ", false, "Отказать и сообщить в службу безопасности", true,
                "Назвать только половину пароля", false);
        question(c, "Как правильно передать файл с данными клиентов коллеге?", QuestionType.SINGLE,
                "Через личный мессенджер", false, "Через корпоративное файловое хранилище", true, "На флешке, оставленной на столе", false);
        question(c, "Что нужно сделать, отходя от рабочего места?", QuestionType.MULTIPLE,
                "Заблокировать компьютер", true, "Убрать документы с конфиденциальными данными", true, "Ничего, офис охраняется", false);
        quizService.updateSettings(c.getId(), 80, 3);
        courseService.publish(c.getId());
        return c;
    }

    private Course serviceCourse(User author) {
        Course c = course(author, "Стандарты обслуживания клиентов",
                "Курс для сотрудников, которые общаются с клиентами: продажи и поддержка. Единые правила общения, "
                        + "работа с возражениями и жалобами, сроки ответа.");
        lesson(c, "Принципы общения с клиентом", """
                Наши принципы: вежливость, конкретика, ответственность.

                • Представляйтесь и называйте компанию в начале разговора.
                • Говорите на языке клиента, без внутреннего жаргона.
                • Не обещайте того, что не можете выполнить; называйте реальные сроки.
                • Завершая разговор, кратко резюмируйте договорённости.""", null);
        lesson(c, "Работа с жалобами", """
                Алгоритм «СЛУШАТЬ»:
                1. Выслушать, не перебивая.
                2. Признать проблему и поблагодарить за обращение.
                3. Уточнить детали и ожидания клиента.
                4. Предложить решение или следующий шаг со сроком.
                5. Зафиксировать обращение в CRM и проконтролировать выполнение.""", null);
        lesson(c, "Сроки и каналы", """
                • Первый ответ на письмо — в течение 4 рабочих часов.
                • Звонок — ответ в течение 3 гудков; если вопрос требует проверки, перезвонить в обещанное время.
                • Каждое обращение фиксируется в CRM с категорией и итогом.""", null);
        question(c, "Каков срок первого ответа на письмо клиента?", QuestionType.SINGLE,
                "В течение 4 рабочих часов", true, "В течение недели", false, "Когда будет время", false);
        question(c, "Что входит в алгоритм работы с жалобой?", QuestionType.MULTIPLE,
                "Выслушать, не перебивая", true, "Спорить, если клиент неправ", false,
                "Предложить решение со сроком", true, "Зафиксировать обращение в CRM", true);
        question(c, "Клиент просит невозможный срок. Как поступить?", QuestionType.SINGLE,
                "Пообещать, чтобы не расстраивать", false, "Честно назвать реальный срок и предложить варианты", true);
        question(c, "Как завершить разговор с клиентом?", QuestionType.SINGLE,
                "Просто попрощаться", false, "Кратко резюмировать договорённости", true, "Положить трубку", false);
        quizService.updateSettings(c.getId(), 70, 2);
        courseService.publish(c.getId());
        return c;
    }

    private Course onboardingCourse(User author) {
        Course c = course(author, "Онбординг: знакомство с компанией",
                "Вводный курс для новых сотрудников: структура компании, ценности, внутренние сервисы и к кому обращаться.");
        lesson(c, "Компания и ценности", """
                Мы ценим открытость, ответственность за результат и уважение к коллегам и клиентам.
                Решения принимаются на основе данных, ошибки разбираются без поиска виноватых.""", null);
        lesson(c, "Внутренние сервисы", """
                • Корпоративная почта и календарь — для встреч и официальной переписки.
                • Учебный центр (эта система) — обязательное и рекомендованное обучение.
                • Портал заявок ИТ — доступы, техника, проблемы с ПО.
                • HR-портал — отпуска, справки, больничные.""", null);
        question(c, "Где оформить заявку на доступ к системе?", QuestionType.SINGLE,
                "В портале заявок ИТ", true, "В личном мессенджере руководителя", false);
        question(c, "Какие ценности компании названы в курсе?", QuestionType.MULTIPLE,
                "Открытость", true, "Ответственность за результат", true, "Поиск виноватых", false);
        question(c, "Где оформить отпуск?", QuestionType.SINGLE,
                "На HR-портале", true, "В учебном центре", false, "В CRM", false);
        quizService.updateSettings(c.getId(), 60, 3);
        courseService.publish(c.getId());
        return c;
    }

    private void draftCourse(User author) {
        Course c = course(author, "Охрана труда в офисе",
                "Черновик курса: эргономика рабочего места, пожарная безопасность, действия при эвакуации.");
        lesson(c, "Эргономика рабочего места", """
                Верхний край монитора — на уровне глаз, расстояние до экрана — 50–70 см.
                Каждый час делайте перерыв на 5 минут: встаньте, разомнитесь, посмотрите вдаль.""", null);
    }

    // ---------- Помощники ----------

    private User user(String email, String name, String department, String position, Role role) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> userService.create(email, password, name, department, position, role));
    }

    private Course course(User author, String title, String description) {
        CourseForm form = new CourseForm();
        form.setTitle(title);
        form.setDescription(description);
        return courseService.create(form, author.getId());
    }

    private void lesson(Course c, String title, String content, String link) {
        LessonForm form = new LessonForm();
        form.setTitle(title);
        form.setContent(content.strip());
        form.setLinkUrl(link);
        courseService.addLesson(c.getId(), form);
        courseRepository.flush();
    }

    private void question(Course c, String text, QuestionType type, Object... options) {
        QuestionForm form = new QuestionForm();
        form.setText(text);
        form.setType(type);
        List<QuestionForm.OptionForm> list = new ArrayList<>();
        for (int i = 0; i < options.length; i += 2) {
            list.add(QuestionForm.OptionForm.of((String) options[i], (Boolean) options[i + 1]));
        }
        form.setOptions(list);
        quizService.add(c.getId(), form);
    }

    private void assign(User manager, Course course, int days, User... employees) {
        AssignForm form = new AssignForm();
        form.setCourseId(course.getId());
        form.setEmployeeIds(java.util.Arrays.stream(employees).map(User::getId).toList());
        form.setDueDate(LocalDate.now().plusDays(days));
        assignmentService.assign(form, manager.getId());
    }

    private Assignment find(User employee, Course course) {
        return assignmentService.forEmployee(employee.getId()).stream()
                .filter(a -> a.getCourse().getId().equals(course.getId()))
                .findFirst().orElseThrow();
    }

    private void studyLessons(User employee, Course course, int count) {
        Assignment a = find(employee, course);
        List<Lesson> lessons = course.getLessons();
        for (int i = 0; i < Math.min(count, lessons.size()); i++) {
            assignmentService.markLessonStudied(a.getId(), lessons.get(i).getId(), employee.getId());
        }
    }

    /** Попытка, в которой верно отвечено на первые correctCount вопросов. */
    private void submit(User employee, Course course, int correctCount) {
        Map<Long, Set<Long>> answers = new HashMap<>();
        int n = 0;
        for (Question q : quizService.questions(course.getId())) {
            if (n++ < correctCount) {
                answers.put(q.getId(), q.correctOptionIds());
            } else {
                AnswerOption wrong = q.getOptions().stream().filter(o -> !o.isCorrect()).findFirst().orElseThrow();
                answers.put(q.getId(), Set.of(wrong.getId()));
            }
        }
        attemptService.submit(find(employee, course).getId(), employee.getId(), answers);
    }

    private void pass(User employee, Course course, int correctCount) {
        studyLessons(employee, course, Integer.MAX_VALUE);
        submit(employee, course, correctCount);
    }

    private void fail(User employee, Course course, int... correctCounts) {
        studyLessons(employee, course, Integer.MAX_VALUE);
        for (int c : correctCounts) {
            submit(employee, course, c);
        }
    }

    private void overdue(User employee, Course course, int daysAgo) {
        find(employee, course).changeDueDate(LocalDate.now().minusDays(daysAgo));
    }

    private void feedback(User employee, Course course, int rating, String comment) {
        feedbackService.leave(find(employee, course).getId(), employee.getId(), rating, comment);
    }
}
