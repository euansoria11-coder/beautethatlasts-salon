package com.beautethatlasts.salon;

import java.io.Console;
import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.beautethatlasts.salon.model.AdminAccount;
import com.beautethatlasts.salon.model.Appointment;
import com.beautethatlasts.salon.model.AppointmentStatus;
import com.beautethatlasts.salon.model.Feedback;
import com.beautethatlasts.salon.model.InventoryItem;
import com.beautethatlasts.salon.model.Payment;
import com.beautethatlasts.salon.model.PaymentStatus;
import com.beautethatlasts.salon.model.SalonService;
import com.beautethatlasts.salon.model.StaffRequest;
import com.beautethatlasts.salon.model.StaffRequestStatus;
import com.beautethatlasts.salon.repository.AdminAccountRepository;
import com.beautethatlasts.salon.repository.AppointmentRepository;
import com.beautethatlasts.salon.repository.FeedbackRepository;
import com.beautethatlasts.salon.repository.InventoryItemRepository;
import com.beautethatlasts.salon.repository.PaymentRepository;
import com.beautethatlasts.salon.repository.ServiceRecordRepository;
import com.beautethatlasts.salon.repository.StaffRequestRepository;
import com.beautethatlasts.salon.service.SalonOperationsService;

final class Main {

    private Main() {
    }

    static void runConsole(ApplicationContext context) {
        ConsoleInput input = new ConsoleInput();
        AdminAccountRepository admins = context.getBean(AdminAccountRepository.class);
        PasswordEncoder passwordEncoder = context.getBean(PasswordEncoder.class);
        AdminAccount admin = authenticate(input, admins, passwordEncoder);
        if (admin == null) {
            return;
        }

        SalonOperationsService operations = context.getBean(SalonOperationsService.class);
        AppointmentRepository appointments = context.getBean(AppointmentRepository.class);
        InventoryItemRepository inventory = context.getBean(InventoryItemRepository.class);
        PaymentRepository payments = context.getBean(PaymentRepository.class);
        ServiceRecordRepository serviceRecords = context.getBean(ServiceRecordRepository.class);
        StaffRequestRepository staffRequests = context.getBean(StaffRequestRepository.class);
        FeedbackRepository feedback = context.getBean(FeedbackRepository.class);
        runMenu(input, admin, operations, appointments, inventory, payments, serviceRecords, staffRequests, feedback);
    }

    private static AdminAccount authenticate(
            ConsoleInput input, AdminAccountRepository admins, PasswordEncoder passwordEncoder) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            String username = input.read("Admin username: ");
            String password = input.readPassword("Admin password: ");
            AdminAccount admin = admins.findByUsername(username)
                    .filter(account -> account != null && account.isEnabled())
                    .filter(account -> passwordEncoder.matches(password, account.getPasswordHash()))
                    .orElse(null);
            if (admin != null) {
                return admin;
            }
            System.out.println("Invalid credentials.");
        }
        System.out.println("Too many failed sign-in attempts.");
        return null;
    }

    private static void runMenu(
            ConsoleInput input,
            AdminAccount admin,
            SalonOperationsService operations,
            AppointmentRepository appointments,
            InventoryItemRepository inventory,
            PaymentRepository payments,
            ServiceRecordRepository serviceRecords,
            StaffRequestRepository staffRequests,
            FeedbackRepository feedback) {
        String actor = admin.getUsername();
        while (true) {
            System.out.println("\n=== SALON DATABASE WORKSPACE ===");
            System.out.println("1. Appointments and status");
            System.out.println("2. Manage service catalog");
            System.out.println("3. Service records");
            System.out.println("4. Manage inventory");
            System.out.println("5. Review staff requests");
            System.out.println("6. Record or update payments");
            System.out.println("7. View reports");
            System.out.println("8. View customer feedback");
            System.out.println("0. Sign out");
            switch (input.readInt("Choose: ")) {
                case 1 -> manageAppointments(input, operations, appointments, actor);
                case 2 -> manageServices(input, operations, actor);
                case 3 -> manageServiceRecords(input, operations, appointments, serviceRecords, actor);
                case 4 -> manageInventory(input, operations, inventory, actor);
                case 5 -> reviewStaffRequests(input, operations, staffRequests, actor);
                case 6 -> managePayments(input, operations, appointments, payments, actor);
                case 7 -> printReport(appointments, inventory, payments, staffRequests);
                case 8 -> printFeedback(feedback);
                case 0 -> {
                    System.out.println("Signed out.");
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void manageAppointments(
            ConsoleInput input, SalonOperationsService operations,
            AppointmentRepository appointments, String actor) {
        List<Appointment> savedAppointments = appointments
                .findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
        if (savedAppointments.isEmpty()) {
            System.out.println("No appointments saved.");
            return;
        }
        savedAppointments.forEach(Main::printAppointment);
        long id = input.readLong("Appointment ID to update (0 to cancel): ");
        if (id == 0) {
            return;
        }
        AppointmentStatus status = input.readEnum("New status", AppointmentStatus.values());
        runOperation(() -> operations.updateAppointmentStatus(id, status, actor, "ADMIN"));
    }

    private static void manageServices(ConsoleInput input, SalonOperationsService operations, String actor) {
        while (true) {
            List<SalonService> services = operations.getServices();
            System.out.println("\n=== SERVICE CATALOG ===");
            services.forEach(service -> System.out.printf("%d. %s (%s) | PHP %s | %d min%n",
                    service.getId(), service.getName(), service.getCode(), service.getPrice(),
                    service.getDurationMinutes()));
            System.out.println("1. Add  2. Update  3. Archive  0. Back");
            switch (input.readInt("Choose: ")) {
                case 1 -> {
                    String code = input.read("Code: ");
                    String name = input.read("Name: ");
                    BigDecimal price = input.readDecimal("Price: PHP ");
                    String description = input.read("Description: ");
                    int duration = input.readInt("Duration in minutes: ");
                    runOperation(() -> operations.addService(
                            code, name, price, description, duration, actor, "ADMIN"));
                }
                case 2 -> {
                    long id = input.readLong("Service ID: ");
                    String name = input.read("New name: ");
                    BigDecimal price = input.readDecimal("New price: PHP ");
                    String description = input.read("New description: ");
                    int duration = input.readInt("New duration in minutes: ");
                    runOperation(() -> operations.updateService(
                            id, name, price, description, duration, actor, "ADMIN"));
                }
                case 3 -> {
                    long id = input.readLong("Service ID to archive: ");
                    runOperation(() -> operations.archiveService(id, actor, "ADMIN"));
                }
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void manageServiceRecords(
            ConsoleInput input, SalonOperationsService operations, AppointmentRepository appointments,
            ServiceRecordRepository records, String actor) {
        records.findAllByOrderByUpdatedAtDesc().forEach(record -> System.out.printf(
                "%d. %s | %s | %s%n", record.getId(), record.getAppointment().getReference(),
                record.getAppointment().getCustomer().getFullName(), record.getNotes()));
        appointments.findAllByOrderByAppointmentDateAscAppointmentTimeAsc().forEach(Main::printAppointment);
        long appointmentId = input.readLong("Appointment ID for service notes (0 to cancel): ");
        if (appointmentId == 0) {
            return;
        }
        String notes = input.read("Service notes: ");
        runOperation(() -> operations.saveServiceRecord(appointmentId, notes, actor, "ADMIN"));
    }

    private static void manageInventory(
            ConsoleInput input, SalonOperationsService operations,
            InventoryItemRepository inventory, String actor) {
        while (true) {
            List<InventoryItem> items = inventory.findAll();
            System.out.println("\n=== INVENTORY ===");
            items.forEach(item -> System.out.printf("%d. %s (%s) | %d %s | reorder at %d%n",
                    item.getId(), item.getName(), item.getSku(), item.getQuantityOnHand(),
                    item.getUnit(), item.getReorderLevel()));
            System.out.println("1. Add  2. Update details  3. Receive/use stock  0. Back");
            switch (input.readInt("Choose: ")) {
                case 1 -> {
                    String sku = input.read("SKU: ");
                    String name = input.read("Name: ");
                    String unit = input.read("Unit: ");
                    int quantity = input.readInt("Starting quantity: ");
                    int threshold = input.readInt("Reorder level: ");
                    runOperation(() -> operations.addInventoryItem(
                            sku, name, unit, quantity, threshold, actor, "ADMIN"));
                }
                case 2 -> {
                    long id = input.readLong("Inventory ID: ");
                    String name = input.read("New name: ");
                    String unit = input.read("New unit: ");
                    int threshold = input.readInt("New reorder level: ");
                    runOperation(() -> operations.updateInventoryItem(
                            id, name, unit, threshold, actor, "ADMIN"));
                }
                case 3 -> {
                    long id = input.readLong("Inventory ID: ");
                    int delta = input.readInt("Quantity change (negative deducts): ");
                    String reason = input.read("Reason: ");
                    runOperation(() -> operations.adjustInventory(id, delta, reason, actor, "ADMIN"));
                }
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void reviewStaffRequests(
            ConsoleInput input, SalonOperationsService operations,
            StaffRequestRepository requests, String actor) {
        List<StaffRequest> pending = requests.findAllByStatusOrderByCreatedAtAsc(StaffRequestStatus.PENDING);
        if (pending.isEmpty()) {
            System.out.println("No pending staff requests.");
            return;
        }
        pending.forEach(request -> System.out.printf("%d. %s | %s | %s%n",
                request.getId(), request.getFullName(), request.getEmail(), request.getRequestedRole()));
        long id = input.readLong("Request ID (0 to cancel): ");
        if (id == 0) {
            return;
        }
        StaffRequestStatus status = input.readEnum("Enter APPROVED or REJECTED",
                new StaffRequestStatus[] {StaffRequestStatus.APPROVED, StaffRequestStatus.REJECTED});
        runOperation(() -> operations.reviewStaffRequest(id, status, actor, "ADMIN"));
    }

    private static void managePayments(
            ConsoleInput input, SalonOperationsService operations,
            AppointmentRepository appointments, PaymentRepository payments, String actor) {
        payments.findAllByOrderByCreatedAtDesc().forEach(payment -> System.out.printf(
                "%d. %s | %s %s | %s%n", payment.getId(), payment.getAppointment().getReference(),
                payment.getCurrency(), payment.getAmount(), payment.getStatus()));
        appointments.findAllByOrderByAppointmentDateAscAppointmentTimeAsc().forEach(Main::printAppointment);
        System.out.println("1. Record payment  2. Update payment status  0. Back");
        switch (input.readInt("Choose: ")) {
            case 1 -> {
                long appointmentId = input.readLong("Appointment ID: ");
                BigDecimal amount = input.readDecimal("Amount: ");
                String currency = input.read("Currency (e.g. PHP): ");
                String method = input.read("Method (CASH/GCASH/CARD): ");
                runOperation(() -> operations.recordPayment(
                        appointmentId, amount, currency, method, actor, "ADMIN"));
            }
            case 2 -> {
                long paymentId = input.readLong("Payment ID: ");
                PaymentStatus status = input.readEnum("Payment status", PaymentStatus.values());
                String providerReference = input.read("Provider reference (optional): ");
                runOperation(() -> operations.updatePaymentStatus(
                        paymentId, status, providerReference, actor, "ADMIN"));
            }
            case 0 -> {
                return;
            }
            default -> System.out.println("Invalid choice.");
        }
    }

    private static void printReport(
            AppointmentRepository appointments, InventoryItemRepository inventory,
            PaymentRepository payments, StaffRequestRepository staffRequests) {
        List<Appointment> appointmentRows = appointments.findAll();
        List<InventoryItem> inventoryRows = inventory.findAll();
        BigDecimal paid = BigDecimal.ZERO;
        for (Payment payment : payments.findAllByOrderByCreatedAtDesc()) {
            if (payment.getStatus() == PaymentStatus.PAID && payment.getAmount() != null) {
                paid = paid.add(payment.getAmount());
            }
        }
        long lowStock = inventoryRows.stream()
                .filter(item -> item.getQuantityOnHand() <= item.getReorderLevel())
                .count();
        long pending = appointmentRows.stream()
                .filter(appointment -> appointment.getStatus() == AppointmentStatus.BOOKED)
                .count();
        System.out.printf("Appointments: %d | Booked: %d | Items: %d | Low stock: %d%n",
                appointmentRows.size(), pending, inventoryRows.size(), lowStock);
        System.out.printf("Recorded paid total: PHP %s | Pending staff requests: %d%n",
                paid, staffRequests.findAllByStatusOrderByCreatedAtAsc(StaffRequestStatus.PENDING).size());
    }

    private static void printFeedback(FeedbackRepository feedbackRepository) {
        List<Feedback> feedback = feedbackRepository.findAllByOrderByCreatedAtDesc();
        if (feedback.isEmpty()) {
            System.out.println("No feedback submitted.");
            return;
        }
        feedback.forEach(entry -> System.out.printf("%s | %d/5 | %s%n",
                entry.getCreatedAt(), entry.getRating(), entry.getComment()));
    }

    private static void printAppointment(Appointment appointment) {
        System.out.printf("%d. %s | %s | %s %s | %s%n",
                appointment.getId(), appointment.getCustomer().getFullName(),
                appointment.getServiceName(), appointment.getAppointmentDate(),
                appointment.getAppointmentTime(), appointment.getStatus());
    }

    private static void runOperation(Runnable operation) {
        try {
            operation.run();
            System.out.println("Saved to database.");
        } catch (IllegalArgumentException exception) {
            System.out.println("Could not save: " + exception.getMessage());
        }
    }

    private static final class ConsoleInput {

        private final Scanner scanner = new Scanner(System.in);
        private final Console console = System.console();

        String read(String prompt) {
            if (console != null) {
                String value = console.readLine("%s", prompt);
                return value == null ? "" : value.trim();
            }
            System.out.print(prompt);
            return scanner.nextLine().trim();
        }

        String readPassword(String prompt) {
            if (console != null) {
                char[] password = console.readPassword("%s", prompt);
                return password == null ? "" : new String(password);
            }
            return read(prompt);
        }

        int readInt(String prompt) {
            while (true) {
                try {
                    return Integer.parseInt(read(prompt));
                } catch (NumberFormatException exception) {
                    System.out.println("Enter a whole number.");
                }
            }
        }

        long readLong(String prompt) {
            while (true) {
                try {
                    return Long.parseLong(read(prompt));
                } catch (NumberFormatException exception) {
                    System.out.println("Enter a valid ID.");
                }
            }
        }

        BigDecimal readDecimal(String prompt) {
            while (true) {
                try {
                    return new BigDecimal(read(prompt));
                } catch (NumberFormatException exception) {
                    System.out.println("Enter a valid amount.");
                }
            }
        }

        <T extends Enum<T>> T readEnum(String prompt, T[] choices) {
            while (true) {
                System.out.print(prompt + " [");
                for (int index = 0; index < choices.length; index++) {
                    if (index > 0) {
                        System.out.print(", ");
                    }
                    System.out.print(choices[index]);
                }
                System.out.println("]");
                String value = read("> ").toUpperCase(java.util.Locale.ROOT);
                for (T choice : choices) {
                    if (choice.name().equals(value)) {
                        return choice;
                    }
                }
                System.out.println("Choose one of the listed values.");
            }
        }
    }
}
