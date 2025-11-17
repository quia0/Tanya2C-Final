package main;

import config.config;
import java.sql.*;
import java.util.Scanner;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

public class main {
    
    // Password hashing method
    private static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashedBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            System.out.println("Error hashing password: " + e.getMessage());
            return null;
        }
    }
    
    public static void main(String[] args) {
        config conf = new config();
        Scanner sc = new Scanner(System.in);
        
        // Initialize database tables
        DatabaseTables.initializeTables(conf);
        
        // Create default admin if not exists
        DatabaseTables.createDefaultAdmin(conf);
        
        boolean exit = false;
        
        while (!exit) {
            System.out.println("\n╔════════════════════════════════════════╗");
            System.out.println("║   CLINIC APPOINTMENT SYSTEM            ║");
            System.out.println("╚════════════════════════════════════════╝");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.print("Enter choice: ");
            
            int choice = sc.nextInt();
            sc.nextLine();
            
            switch (choice) {
                case 1:
                    loginMenu(conf, sc);
                    break;
                case 2:
                    registerUser(conf, sc);
                    break;
                case 3:
                    exit = true;
                    System.out.println("Thank you for using Clinic Appointment System!");
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
        sc.close();
    }
    
    private static void registerUser(config conf, Scanner sc) {
        // Suppress "Connection Successful" messages
        java.io.PrintStream originalOut = System.out;
        java.io.PrintStream dummyOut = new java.io.PrintStream(new java.io.OutputStream() {
            public void write(int b) {}
        });
        
        System.out.println("\n=== USER REGISTRATION ===");
        
        System.out.print("Enter username: ");
        String username = sc.nextLine();
        
        // Check if username already exists (silently)
        String checkSql = "SELECT COUNT(*) as count FROM tbl_users WHERE username = ?";
        Connection checkConn = null;
        try {
            System.setOut(dummyOut); // Suppress output
            checkConn = conf.connectDB();
            System.setOut(originalOut); // Restore output
            
            PreparedStatement pstmt = checkConn.prepareStatement(checkSql);
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next() && rs.getInt("count") > 0) {
                System.out.println("\n✗ Username already exists! Please choose a different username.");
                rs.close();
                pstmt.close();
                checkConn.close();
                return;
            }
            rs.close();
            pstmt.close();
            checkConn.close();
            
        } catch (SQLException e) {
            System.setOut(originalOut); // Restore output in case of error
            System.out.println("Error checking username: " + e.getMessage());
            if (checkConn != null) {
                try { checkConn.close(); } catch (SQLException ex) {}
            }
            return;
        }
        
        System.out.print("Enter password: ");
        String password = sc.nextLine();
        
        System.out.print("Enter full name: ");
        String fullName = sc.nextLine();
        
        System.out.print("Enter email: ");
        String email = sc.nextLine();
        
        // Check if email already exists (silently)
        String emailCheckSql = "SELECT COUNT(*) as count FROM tbl_users WHERE email = ?";
        Connection emailConn = null;
        try {
            System.setOut(dummyOut); // Suppress output
            emailConn = conf.connectDB();
            System.setOut(originalOut); // Restore output
            
            PreparedStatement pstmt = emailConn.prepareStatement(emailCheckSql);
            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next() && rs.getInt("count") > 0) {
                System.out.println("\n✗ Email already exists! Please use a different email.");
                rs.close();
                pstmt.close();
                emailConn.close();
                return;
            }
            rs.close();
            pstmt.close();
            emailConn.close();
            
        } catch (SQLException e) {
            System.setOut(originalOut); // Restore output in case of error
            System.out.println("Error checking email: " + e.getMessage());
            if (emailConn != null) {
                try { emailConn.close(); } catch (SQLException ex) {}
            }
            return;
        }
        
        System.out.print("Enter phone: ");
        String phone = sc.nextLine();
        
        System.out.println("\nSelect Role:");
        System.out.println("1. Doctor");
        System.out.println("2. Clinic Staff");
        System.out.print("Enter choice: ");
        int roleChoice = sc.nextInt();
        sc.nextLine();
        
        String role = roleChoice == 1 ? "Doctor" : "Clinic Staff";
        
        String sql = "INSERT INTO tbl_users (username, password, full_name, role, email, phone, is_approved) VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        System.setOut(dummyOut); // Suppress output
        conf.addRecord(sql, username, hashPassword(password), fullName, role, email, phone, 0);
        System.setOut(originalOut); // Restore output
        
        System.out.println("\n✓ Registration successful! Please wait for admin approval before logging in.");
    }
    
    private static void loginMenu(config conf, Scanner sc) {
        // Suppress "Connection Successful" messages
        java.io.PrintStream originalOut = System.out;
        java.io.PrintStream dummyOut = new java.io.PrintStream(new java.io.OutputStream() {
            public void write(int b) {}
        });
        
        System.out.println("\n=== LOGIN ===");
        System.out.print("Enter username: ");
        String username = sc.nextLine();
        
        System.out.print("Enter password: ");
        String password = sc.nextLine();
        
        String hashedPassword = hashPassword(password);
        
        String sql = "SELECT * FROM tbl_users WHERE username = ? AND password = ?";
        Connection conn = null;
        try {
            System.setOut(dummyOut); // Suppress output
            conn = conf.connectDB();
            System.setOut(originalOut); // Restore output
            
            PreparedStatement pstmt = conn.prepareStatement(sql);
            
            pstmt.setString(1, username);
            pstmt.setString(2, hashedPassword);
            
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                int isApproved = rs.getInt("is_approved");
                String role = rs.getString("role");
                int userId = rs.getInt("user_id");
                String fullName = rs.getString("full_name");
                
                if (isApproved == 0 && !role.equals("Admin")) {
                    System.out.println("\n✗ Your account is pending admin approval. Please try again later.");
                    rs.close();
                    pstmt.close();
                    conn.close();
                    return;
                }
                
                System.out.println("\n✓ Login successful! Welcome, " + fullName);
                
                rs.close();
                pstmt.close();
                conn.close();
                
                switch (role) {
                    case "Doctor":
                        doctorMenu(conf, sc, userId, fullName);
                        break;
                    case "Clinic Staff":
                        staffMenu(conf, sc, userId, fullName);
                        break;
                    case "Admin":
                        adminMenu(conf, sc, userId, fullName);
                        break;
                }
            } else {
                System.out.println("\n✗ Invalid username or password!");
                rs.close();
                pstmt.close();
                conn.close();
            }
            
        } catch (SQLException e) {
            System.setOut(originalOut); // Restore output in case of error
            System.out.println("Error during login: " + e.getMessage());
            if (conn != null) {
                try { conn.close(); } catch (SQLException ex) {}
            }
        }
    }
    
    private static void doctorMenu(config conf, Scanner sc, int userId, String fullName) {
        boolean logout = false;
        
        while (!logout) {
            System.out.println("\n╔════════════════════════════════════════╗");
            System.out.println("║   DOCTOR PANEL - " + fullName);
            System.out.println("╚════════════════════════════════════════╝");
            System.out.println("1. Add Patient");
            System.out.println("2. View Patients");
            System.out.println("3. Add Service");
            System.out.println("4. View Services");
            System.out.println("5. Create Appointment");
            System.out.println("6. View My Appointments");
            System.out.println("7. Update Appointment Status");
            System.out.println("8. Logout");
            System.out.print("Enter choice: ");
            
            int choice = sc.nextInt();
            sc.nextLine();
            
            switch (choice) {
                case 1:
                    addPatient(conf, sc, userId);
                    break;
                case 2:
                    viewPatients(conf);
                    break;
                case 3:
                    addService(conf, sc, userId);
                    break;
                case 4:
                    viewServices(conf);
                    break;
                case 5:
                    createAppointment(conf, sc, userId, userId);
                    break;
                case 6:
                    viewDoctorAppointments(conf, userId);
                    break;
                case 7:
                    updateAppointmentStatus(conf, sc);
                    break;
                case 8:
                    logout = true;
                    System.out.println("Logged out successfully!");
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
    
    private static void staffMenu(config conf, Scanner sc, int userId, String fullName) {
        boolean logout = false;
        
        while (!logout) {
            System.out.println("\n╔════════════════════════════════════════╗");
            System.out.println("║   STAFF PANEL - " + fullName);
            System.out.println("╚════════════════════════════════════════╝");
            System.out.println("1. Register New Patient");
            System.out.println("2. View Patients");
            System.out.println("3. Update Patient Information");
            System.out.println("4. Schedule Appointment");
            System.out.println("5. View All Appointments");
            System.out.println("6. Cancel Appointment");
            System.out.println("7. Logout");
            System.out.print("Enter choice: ");
            
            int choice = sc.nextInt();
            sc.nextLine();
            
            switch (choice) {
                case 1:
                    addPatient(conf, sc, userId);
                    break;
                case 2:
                    viewPatients(conf);
                    break;
                case 3:
                    updatePatient(conf, sc);
                    break;
                case 4:
                    scheduleAppointment(conf, sc, userId);
                    break;
                case 5:
                    viewAllAppointments(conf);
                    break;
                case 6:
                    cancelAppointment(conf, sc);
                    break;
                case 7:
                    logout = true;
                    System.out.println("Logged out successfully!");
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
    
    private static void adminMenu(config conf, Scanner sc, int userId, String fullName) {
        boolean logout = false;
        
        while (!logout) {
            System.out.println("\n╔════════════════════════════════════════╗");
            System.out.println("║   ADMIN PANEL - " + fullName);
            System.out.println("╚════════════════════════════════════════╝");
            System.out.println("1. View Pending User Approvals");
            System.out.println("2. Approve/Reject Users");
            System.out.println("3. View All Users");
            System.out.println("4. View All Patients");
            System.out.println("5. View All Appointments");
            System.out.println("6. View All Services");
            System.out.println("7. Generate Reports");
            System.out.println("8. Logout");
            System.out.print("Enter choice: ");
            
            int choice = sc.nextInt();
            sc.nextLine();
            
            switch (choice) {
                case 1:
                    viewPendingUsers(conf);
                    break;
                case 2:
                    approveRejectUsers(conf, sc);
                    break;
                case 3:
                    viewAllUsers(conf);
                    break;
                case 4:
                    viewPatients(conf);
                    break;
                case 5:
                    viewAllAppointments(conf);
                    break;
                case 6:
                    viewServices(conf);
                    break;
                case 7:
                    generateReports(conf);
                    break;
                case 8:
                    logout = true;
                    System.out.println("Logged out successfully!");
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
    
    private static void addPatient(config conf, Scanner sc, int userId) {
        System.out.println("\n=== ADD NEW PATIENT ===");
        
        System.out.print("First Name: ");
        String firstName = sc.nextLine();
        
        System.out.print("Last Name: ");
        String lastName = sc.nextLine();
        
        System.out.print("Date of Birth (YYYY-MM-DD): ");
        String dob = sc.nextLine();
        
        System.out.print("Gender (M/F): ");
        String gender = sc.nextLine();
        
        System.out.print("Phone: ");
        String phone = sc.nextLine();
        
        System.out.print("Email: ");
        String email = sc.nextLine();
        
        System.out.print("Address: ");
        String address = sc.nextLine();
        
        System.out.print("Medical History: ");
        String medicalHistory = sc.nextLine();
        
        String sql = "INSERT INTO tbl_patients (first_name, last_name, date_of_birth, gender, phone, email, address, medical_history, registered_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        conf.addRecord(sql, firstName, lastName, dob, gender, phone, email, address, medicalHistory, userId);
        
        System.out.println("✓ Patient added successfully!");
    }
    
    private static void viewPatients(config conf) {
        String sql = "SELECT patient_id, first_name, last_name, date_of_birth, gender, phone, email FROM tbl_patients";
        String[] headers = {"ID", "First Name", "Last Name", "DOB", "Gender", "Phone", "Email"};
        String[] columns = {"patient_id", "first_name", "last_name", "date_of_birth", "gender", "phone", "email"};
        conf.viewRecords(sql, headers, columns);
    }
    
    private static void updatePatient(config conf, Scanner sc) {
        System.out.print("\nEnter Patient ID to update: ");
        int patientId = sc.nextInt();
        sc.nextLine();
        
        System.out.print("New Phone: ");
        String phone = sc.nextLine();
        
        System.out.print("New Email: ");
        String email = sc.nextLine();
        
        System.out.print("New Address: ");
        String address = sc.nextLine();
        
        String sql = "UPDATE tbl_patients SET phone = ?, email = ?, address = ? WHERE patient_id = ?";
        conf.updateRecord(sql, phone, email, address, patientId);
        
        System.out.println("✓ Patient information updated!");
    }
    
    private static void addService(config conf, Scanner sc, int userId) {
        System.out.println("\n=== ADD NEW SERVICE ===");
        
        System.out.print("Service Name: ");
        String serviceName = sc.nextLine();
        
        System.out.print("Description: ");
        String description = sc.nextLine();
        
        System.out.print("Price: ");
        double price = sc.nextDouble();
        
        System.out.print("Duration (minutes): ");
        int duration = sc.nextInt();
        sc.nextLine();
        
        String sql = "INSERT INTO tbl_services (service_name, description, price, duration_minutes, created_by) VALUES (?, ?, ?, ?, ?)";
        conf.addRecord(sql, serviceName, description, price, duration, userId);
        
        System.out.println("✓ Service added successfully!");
    }
    
    private static void viewServices(config conf) {
        String sql = "SELECT service_id, service_name, description, price, duration_minutes FROM tbl_services";
        String[] headers = {"ID", "Service Name", "Description", "Price", "Duration (min)"};
        String[] columns = {"service_id", "service_name", "description", "price", "duration_minutes"};
        conf.viewRecords(sql, headers, columns);
    }
    
    private static void createAppointment(config conf, Scanner sc, int doctorId, int createdBy) {
        System.out.println("\n=== CREATE APPOINTMENT ===");
        
        viewPatients(conf);
        System.out.print("\nEnter Patient ID: ");
        int patientId = sc.nextInt();
        sc.nextLine();
        
        viewServices(conf);
        System.out.print("\nEnter Service ID: ");
        int serviceId = sc.nextInt();
        sc.nextLine();
        
        System.out.print("Appointment Date (YYYY-MM-DD): ");
        String date = sc.nextLine();
        
        System.out.print("Appointment Time (HH:MM): ");
        String time = sc.nextLine();
        
        System.out.print("Notes: ");
        String notes = sc.nextLine();
        
        String sql = "INSERT INTO tbl_appointments (patient_id, doctor_id, service_id, appointment_date, appointment_time, notes, created_by) VALUES (?, ?, ?, ?, ?, ?, ?)";
        conf.addRecord(sql, patientId, doctorId, serviceId, date, time, notes, createdBy);
        
        System.out.println("✓ Appointment created successfully!");
    }
    
    private static void scheduleAppointment(config conf, Scanner sc, int createdBy) {
        System.out.println("\n=== SCHEDULE APPOINTMENT ===");
        
        // View doctors
        System.out.println("\nAvailable Doctors:");
        String doctorSql = "SELECT user_id, full_name FROM tbl_users WHERE role = 'Doctor' AND is_approved = 1";
        String[] doctorHeaders = {"ID", "Doctor Name"};
        String[] doctorColumns = {"user_id", "full_name"};
        conf.viewRecords(doctorSql, doctorHeaders, doctorColumns);
        
        System.out.print("\nEnter Doctor ID: ");
        int doctorId = sc.nextInt();
        sc.nextLine();
        
        createAppointment(conf, sc, doctorId, createdBy);
    }
    
    private static void viewDoctorAppointments(config conf, int doctorId) {
        String sql = "SELECT a.appointment_id, p.first_name || ' ' || p.last_name as patient_name, "
                + "s.service_name, a.appointment_date, a.appointment_time, a.status "
                + "FROM tbl_appointments a "
                + "JOIN tbl_patients p ON a.patient_id = p.patient_id "
                + "JOIN tbl_services s ON a.service_id = s.service_id "
                + "WHERE a.doctor_id = " + doctorId;
        
        String[] headers = {"Appt ID", "Patient", "Service", "Date", "Time", "Status"};
        String[] columns = {"appointment_id", "patient_name", "service_name", "appointment_date", "appointment_time", "status"};
        conf.viewRecords(sql, headers, columns);
    }
    
    private static void viewAllAppointments(config conf) {
        String sql = "SELECT a.appointment_id, p.first_name || ' ' || p.last_name as patient_name, "
                + "d.full_name as doctor_name, s.service_name, a.appointment_date, a.appointment_time, a.status "
                + "FROM tbl_appointments a "
                + "JOIN tbl_patients p ON a.patient_id = p.patient_id "
                + "JOIN tbl_users d ON a.doctor_id = d.user_id "
                + "JOIN tbl_services s ON a.service_id = s.service_id";
        
        String[] headers = {"Appt ID", "Patient", "Doctor", "Service", "Date", "Time", "Status"};
        String[] columns = {"appointment_id", "patient_name", "doctor_name", "service_name", "appointment_date", "appointment_time", "status"};
        conf.viewRecords(sql, headers, columns);
    }
    
    private static void updateAppointmentStatus(config conf, Scanner sc) {
        System.out.print("\nEnter Appointment ID: ");
        int appointmentId = sc.nextInt();
        sc.nextLine();
        
        System.out.println("\nSelect Status:");
        System.out.println("1. Scheduled");
        System.out.println("2. Completed");
        System.out.println("3. Cancelled");
        System.out.println("4. No Show");
        System.out.print("Enter choice: ");
        int statusChoice = sc.nextInt();
        sc.nextLine();
        
        String status = "";
        switch (statusChoice) {
            case 1: status = "Scheduled"; break;
            case 2: status = "Completed"; break;
            case 3: status = "Cancelled"; break;
            case 4: status = "No Show"; break;
            default: status = "Scheduled";
        }
        
        String sql = "UPDATE tbl_appointments SET status = ? WHERE appointment_id = ?";
        conf.updateRecord(sql, status, appointmentId);
        
        System.out.println("✓ Appointment status updated!");
    }
    
    private static void cancelAppointment(config conf, Scanner sc) {
        System.out.print("\nEnter Appointment ID to cancel: ");
        int appointmentId = sc.nextInt();
        sc.nextLine();
        
        String sql = "UPDATE tbl_appointments SET status = ? WHERE appointment_id = ?";
        conf.updateRecord(sql, "Cancelled", appointmentId);
        
        System.out.println("✓ Appointment cancelled successfully!");
    }
    
    private static void viewPendingUsers(config conf) {
        String sql = "SELECT user_id, username, full_name, role, email, phone FROM tbl_users WHERE is_approved = 0";
        String[] headers = {"ID", "Username", "Full Name", "Role", "Email", "Phone"};
        String[] columns = {"user_id", "username", "full_name", "role", "email", "phone"};
        conf.viewRecords(sql, headers, columns);
    }
    
    private static void approveRejectUsers(config conf, Scanner sc) {
        // Manually view pending users with proper connection handling
        System.out.println("\n=== PENDING USER APPROVALS ===");
        String viewSql = "SELECT user_id, username, full_name, role, email, phone FROM tbl_users WHERE is_approved = 0";
        
        Connection viewConn = null;
        try {
            viewConn = conf.connectDB();
            Statement stmt = viewConn.createStatement();
            stmt.execute("PRAGMA busy_timeout=5000;");
            
            PreparedStatement pstmt = viewConn.prepareStatement(viewSql);
            ResultSet rs = pstmt.executeQuery();
            
            System.out.println("--------------------------------------------------------------------------------");
            System.out.printf("| %-5s | %-15s | %-20s | %-12s | %-20s |%n", "ID", "Username", "Full Name", "Role", "Email");
            System.out.println("--------------------------------------------------------------------------------");
            
            boolean hasRecords = false;
            while (rs.next()) {
                hasRecords = true;
                System.out.printf("| %-5d | %-15s | %-20s | %-12s | %-20s |%n",
                    rs.getInt("user_id"),
                    rs.getString("username"),
                    rs.getString("full_name"),
                    rs.getString("role"),
                    rs.getString("email"));
            }
            System.out.println("--------------------------------------------------------------------------------");
            
            rs.close();
            pstmt.close();
            stmt.close();
            viewConn.close();
            
            if (!hasRecords) {
                System.out.println("No pending approvals.");
                return;
            }
            
        } catch (SQLException e) {
            System.out.println("Error viewing pending users: " + e.getMessage());
            if (viewConn != null) {
                try { viewConn.close(); } catch (SQLException ex) {}
            }
            return;
        }
        
        // Wait for connection to fully close
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.print("\nEnter User ID to approve/reject (0 to cancel): ");
        int userId = sc.nextInt();
        sc.nextLine();
        
        if (userId == 0) return;
        
        System.out.println("1. Approve");
        System.out.println("2. Reject");
        System.out.print("Enter choice: ");
        int choice = sc.nextInt();
        sc.nextLine();
        
        // Perform the approval/rejection with a fresh connection
        String sql = "";
        if (choice == 1) {
            sql = "UPDATE tbl_users SET is_approved = 1 WHERE user_id = ?";
        } else if (choice == 2) {
            sql = "DELETE FROM tbl_users WHERE user_id = ?";
        } else {
            System.out.println("Invalid choice!");
            return;
        }
        
        Connection updateConn = null;
        try {
            updateConn = conf.connectDB();
            updateConn.setAutoCommit(false); // Manual commit
            
            Statement stmt = updateConn.createStatement();
            stmt.execute("PRAGMA busy_timeout=5000;");
            stmt.close();
            
            PreparedStatement pstmt = updateConn.prepareStatement(sql);
            pstmt.setInt(1, userId);
            int affected = pstmt.executeUpdate();
            
            updateConn.commit(); // Explicitly commit
            pstmt.close();
            updateConn.close();
            
            if (affected > 0) {
                if (choice == 1) {
                    System.out.println("✓ User approved successfully!");
                } else {
                    System.out.println("✓ User rejected and removed!");
                }
            } else {
                System.out.println("✗ User ID not found!");
            }
            
        } catch (SQLException e) {
            System.out.println("Error processing user: " + e.getMessage());
            if (updateConn != null) {
                try {
                    updateConn.rollback();
                    updateConn.close();
                } catch (SQLException ex) {}
            }
        }
        
        // Final delay
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    private static void viewAllUsers(config conf) {
        String sql = "SELECT user_id, username, full_name, role, email, phone, is_approved FROM tbl_users";
        String[] headers = {"ID", "Username", "Full Name", "Role", "Email", "Phone", "Approved"};
        String[] columns = {"user_id", "username", "full_name", "role", "email", "phone", "is_approved"};
        conf.viewRecords(sql, headers, columns);
    }
    
    private static void generateReports(config conf) {
        System.out.println("\n╔════════════════════════════════════════╗");
        System.out.println("║   CLINIC STATISTICS REPORT             ║");
        System.out.println("╚════════════════════════════════════════╝");
        
        try (Connection conn = conf.connectDB();
             Statement stmt = conn.createStatement()) {
            
            // Total patients
            ResultSet rs1 = stmt.executeQuery("SELECT COUNT(*) as total FROM tbl_patients");
            if (rs1.next()) {
                System.out.println("Total Patients: " + rs1.getInt("total"));
            }
            
            // Total appointments
            ResultSet rs2 = stmt.executeQuery("SELECT COUNT(*) as total FROM tbl_appointments");
            if (rs2.next()) {
                System.out.println("Total Appointments: " + rs2.getInt("total"));
            }
            
            // Appointments by status
            ResultSet rs3 = stmt.executeQuery("SELECT status, COUNT(*) as count FROM tbl_appointments GROUP BY status");
            System.out.println("\nAppointments by Status:");
            while (rs3.next()) {
                System.out.println("  " + rs3.getString("status") + ": " + rs3.getInt("count"));
            }
            
            // Total services
            ResultSet rs4 = stmt.executeQuery("SELECT COUNT(*) as total FROM tbl_services");
            if (rs4.next()) {
                System.out.println("\nTotal Services: " + rs4.getInt("total"));
            }
            
            // Total users by role
            ResultSet rs5 = stmt.executeQuery("SELECT role, COUNT(*) as count FROM tbl_users GROUP BY role");
            System.out.println("\nUsers by Role:");
            while (rs5.next()) {
                System.out.println("  " + rs5.getString("role") + ": " + rs5.getInt("count"));
            }
            
        } catch (SQLException e) {
            System.out.println("Error generating reports: " + e.getMessage());
        }
    }
}