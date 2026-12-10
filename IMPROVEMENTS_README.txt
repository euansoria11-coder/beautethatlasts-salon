BEAUTE THAT LASTS - IMPROVED PROJECT

WHAT WAS UPDATED
1. Customer registration now creates a real customer account.
2. Customer sign-in now authenticates email and BCrypt-hashed password.
3. Admin and customer accounts use role-based authorization.
4. Admin pages require ADMIN role; customer account routes require CUSTOMER role.
5. Logout now uses a POST request and invalidates the session.
6. Removed demo customer details prefilled in the booking form.
7. Booking checks past appointment times and overlapping active appointments using each service duration.
8. Appointment records now store the booked service duration. Existing records receive a 60-minute default when the schema is updated.
9. Payment recording checks remaining balance, positive amount, two-decimal precision, currency format, and supported payment methods.
10. Payment status changes also check for overpayment.
11. Staff access requests validate email, length, and the roles currently offered by the form (Stylist, Front desk, Staff).
12. Added input-length and value checks for service, inventory, feedback, and service-record data.
13. The server listens on all network interfaces. For local-only use, change server.address in src/main/resources/application.properties to 127.0.0.1.

HOW TO USE CUSTOMER ACCOUNT
- Open /user/page1 to sign in.
- Open /customer/register to create an account.
- Use the registered email and password to sign in.
- Customer passwords are stored as BCrypt hashes, not plain text.

ADMIN ACCOUNT
- Open /admin/page1.
- Admin bootstrap account is created only when the database has no admin account and DB_ADMIN_USERNAME and DB_ADMIN_PASSWORD are configured.
- Do not use a weak password or commit production credentials into source control.

DATABASE
- The project uses spring.jpa.hibernate.ddl-auto=update, so the new customer password/enabled fields and appointment duration field are added when the application starts.
- Back up salon_db before running an updated application against an existing database.

TESTING NOTE
- The Maven wrapper test command could not complete in the preparation environment because the Maven distribution could not be downloaded.
- On Windows, run: .\\mvnw.cmd test
- Then run the app using your existing Spring Boot / VS Code workflow.
- Test customer registration, customer login/logout, admin login, booking conflicts, payment limits, and all existing admin pages before using real salon data.

SCOPE NOTE
- Existing page layouts and modules were retained. No real online payment gateway was added; payment entries remain staff-recorded as in the existing project.
- Booking conflict prevention treats the salon as one shared appointment resource because the current data model does not assign staff members or chairs to appointments. If multiple stylists/chairs can serve customers at the same time, the data model must be extended with staff/resource assignment before allowing parallel bookings.
ADMIN SIDEBAR NAVIGATION UPDATE
- Consolidated workflow steps 06/07 into one Services menu item (06).
- Consolidated workflow steps 08/09 into one Service Processing menu item (08).
- Consolidated workflow steps 10/11/12/13 into one Payment menu item (12).
- Consolidated workflow steps 14/15/16/17/18/19/20 into one Inventory menu item (14).
- Kept the underlying workflow pages and in-page next-step links; only duplicate sidebar entries were removed.
LATEST UPDATE - CUSTOMER ACCOUNT AND NAVIGATION
- Removed numeric prefixes from admin sidebar links while preserving the current visual design.
- Removed duplicate sidebar entries that led to the same appointment/service-record screens.
- Customer booking pages and appointment submission now require a signed-in CUSTOMER account.
- Appointment ownership is taken from the authenticated account, not editable form values.
- Customers can no longer create bookings as guests through the booking service.
- Appointment receipt lookup checks that the signed-in customer owns the reference.
- Added a customer dashboard with the signed-in customer's appointment history and payment records.
- Customer audit events are labeled CUSTOMER rather than ADMIN.
- Updated booking confirmation wording so a BOOKED appointment is described as a request awaiting salon confirmation.
- Online payment provider integration is still not included. CASH is onsite; GCash, card, and bank-transfer methods can be recorded and manually verified by staff. A real online checkout requires a selected payment provider and merchant credentials.

BUILD VERIFICATION
- The Maven test command was attempted after the latest changes, but the Maven wrapper could not download Maven 3.10.0 because the preparation environment could not reach repo.maven.apache.org. Run .\mvnw.cmd test on the Windows machine with internet access before replacing your working project.
