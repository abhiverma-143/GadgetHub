package in.gadgethub.servlet;

import java.io.IOException;
import javax.servlet.*;
import javax.servlet.http.*;
import java.sql.*;

public class RegisterServlet extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String name = request.getParameter("user_name");
        String email = request.getParameter("user_email");
        String address = request.getParameter("address");
        String mobile = request.getParameter("mobile");
        String pincode = request.getParameter("pincode");
        String password = request.getParameter("password");
        String cpassword = request.getParameter("cpassword");

        String message;

        if (!password.equals(cpassword)) {
            message = "Passwords do not match!";
        } else {
            // --- Database Connection Example (optional) ---
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/testdb", "root", "password");

                PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users (name, email, address, mobile, pincode, password) VALUES (?, ?, ?, ?, ?, ?)");
                ps.setString(1, name);
                ps.setString(2, email);
                ps.setString(3, address);
                ps.setString(4, mobile);
                ps.setString(5, pincode);
                ps.setString(6, password);

                int rows = ps.executeUpdate();
                con.close();

                if (rows > 0) {
                    message = "Registration successful for " + name + "!";
                } else {
                    message = "Registration failed. Please try again.";
                }

            } catch (Exception e) {
                e.printStackTrace();
                message = "Error: " + e.getMessage();
            }
        }

        // Pass message back to JSP
        request.setAttribute("message", message);
        RequestDispatcher rd = request.getRequestDispatcher("register.jsp");
        rd.forward(request, response);
    }
}
