package in.gadgethub.dao.impl;

import in.gadgethub.dao.OrderDAO;
import in.gadgethub.pojo.CartPojo;
import in.gadgethub.pojo.OrderDetailsPojo;
import in.gadgethub.pojo.OrderPojo;
import in.gadgethub.pojo.TransactionPojo;
import in.gadgethub.utility.DBUtil;
import in.gadgethub.utility.IDutil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Vermaji
 */
public class OrderDAOImpl implements OrderDAO {

    @Override
    public boolean addOrder(OrderPojo order) {
        boolean status = false;
        Connection conn = DBUtil.provideConnection();
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement("Insert into orders values(?,?,?,?,?)");
            ps.setString(1, order.getOrderId());
            ps.setString(2, order.getProdId());
            ps.setInt(3, order.getQuantity());
            ps.setDouble(4, order.getAmount());
            ps.setInt(5, 0);
            int count = ps.executeUpdate();
            status = count > 0;
        } catch (SQLException ex) {
            System.out.println("Error in addOrder:" + ex);
            ex.printStackTrace();
        }
        DBUtil.closeStatement(ps);
        return status;
    }

    @Override
    public boolean addTransaction(TransactionPojo transaction) {
        boolean status = false;
        Connection conn = DBUtil.provideConnection();
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement("Insert into transactions values(?,?,?,?)");
            ps.setString(1, transaction.getTransactionId());
            ps.setString(2, transaction.getUseremail());
            java.util.Date d1 = transaction.getTransTime();
            java.sql.Date d2 = new java.sql.Date(d1.getTime());
            ps.setDate(3, d2);
            ps.setDouble(4, transaction.getAmount());
            int count = ps.executeUpdate();
            status = count > 0;
        } catch (SQLException ex) {
            System.out.println("Error in addTransaction:" + ex);
            ex.printStackTrace();
        }
        DBUtil.closeStatement(ps);
        return status;

    }

    @Override
    public List<OrderPojo> getAllOrders() {
        List<OrderPojo> orderList = new ArrayList<>();
        Connection conn = DBUtil.provideConnection();
        Statement st = null;
        ResultSet rs = null;
        try {
            st = conn.createStatement();
            rs = st.executeQuery("Select * from Orders");
            while (rs.next()) {
                OrderPojo order = new OrderPojo();
                order.setOrderId(rs.getString("orderId"));
                order.setProdId(rs.getString("prodId"));
                order.setQuantity(rs.getInt("quantity"));
                order.setShipped(rs.getInt("shipped"));
                order.setAmount(rs.getDouble("amount"));
                orderList.add(order);
            }
        } catch (SQLException ex) {
            System.out.println("Error in getAllOrders:" + ex);
            ex.printStackTrace();
        }
        DBUtil.closeStatement(st);
        DBUtil.closeResultSet(rs);
        return orderList;
    }

    @Override
    public List<OrderDetailsPojo> getAllOrderDetails(String userEmailId) {
        List<OrderDetailsPojo> orderList = new ArrayList<>();
        Connection conn = DBUtil.provideConnection();
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement("Select p.pid as prodid, o.orderid as orderid, o.shipped as shipped, p.image as image, p.name as pname, o.quatity as qty, o.amount as amount, t.transtime as time FROM order o, products p, trasactions t where o.orderid=t.transid and o.pid=p.pid and t.useremail=?");
            ps.setString(1, userEmailId);
            rs = ps.executeQuery();
            while (rs.next()) {
                OrderDetailsPojo orderDetails = new OrderDetailsPojo();
                orderDetails.setOrderId(rs.getString("orderid"));
                orderDetails.setProdImage(rs.getAsciiStream("image"));
                orderDetails.setProdId(rs.getString("prodid"));
                orderDetails.setProdName(rs.getString("pname"));
                orderDetails.setQuantity(rs.getInt("qty"));
                orderDetails.setAmount(rs.getDouble("amount"));
                orderDetails.setTime(rs.getTimestamp("time"));
                orderDetails.setShipped(rs.getInt("shipped"));
                orderList.add(orderDetails);
            }

        } catch (SQLException ex) {
            System.out.println("Error in getAllOrdersDetails:" + ex);
            ex.printStackTrace();
        }
        DBUtil.closeStatement(ps);
        DBUtil.closeResultSet(rs);
        return orderList;
    }

    @Override
    public String shipNow(String orderId, String prodId) {
        String status = "Failure";
        Connection conn = DBUtil.provideConnection();
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement("Update orders set shipped=1 where orderid=? and prodid=?");
            ps.setString(1, orderId);
            ps.setString(2, prodId);
            int count = ps.executeUpdate();
            if (count > 0) {
                status = "Order has shipped successfully";
            }
        } catch (SQLException ex) {
            System.out.println("Error in getAllOrders:" + ex);
            ex.printStackTrace();
        }
        DBUtil.closeStatement(ps);
        return status;
    }

    @Override
    public String paymentSuccess(String username, double paidAmount) {
        String status = "Order Placement Failed!!";
        CartDAOImpl cartDao = new CartDAOImpl();
        List<CartPojo> cartList = cartDao.getAllCartItems(username);
        if (cartList.isEmpty()) {
            return status;
        }
        String transactionId = IDutil.generateTransId();
        TransactionPojo trPojo = new TransactionPojo();
        trPojo.setTransactionId(transactionId);
        trPojo.setUseremail(username);
        trPojo.setAmount(paidAmount);
        trPojo.setTransTime(new java.util.Date());
        boolean result = addTransaction(trPojo);
        if (result == false) {
            return status;
        }
        boolean ordered = true;
        ProductDaoImpl productDAO = new ProductDaoImpl();
        for (CartPojo cartPojo : cartList) {
            double amount = productDAO.getProductPrice(cartPojo.getProdId()) * cartPojo.getQuantity();
            OrderPojo order = new OrderPojo();
            order.setOrderId(transactionId);
            order.setProdId(cartPojo.getProdId());
            order.setQuantity(cartPojo.getQuantity());
            order.setAmount(amount);
            order.setShipped(0);
            ordered = addOrder(order);
            if (!ordered) {
                break;
            }
            ordered = cartDao.removeAProduct(cartPojo.getUseremail(), cartPojo.getProdId());
            if (!ordered) {
                break;
            }
            ordered = productDAO.sellNProduct(cartPojo.getProdId(), cartPojo.getQuantity());
            if (!ordered) {
                break;
            }
        }
        if (ordered) {
            status = "Order Placed Successfully!";
            System.out.println("Transaction successfully:" + transactionId);
        } else {
            System.out.println("Transaction failed:" + transactionId);
        }
        return status;
    }

    @Override
    public int getSoldQuantity(String prodId) {
        Connection conn = DBUtil.provideConnection();
        PreparedStatement ps = null;
        ResultSet rs = null;
        int quantity = 0;
        try {
            ps = conn.prepareStatement("select sum(quantity) as quant from orders where prodid=?");
            ps.setString(1, prodId);
            rs = ps.executeQuery();
            if (rs.next()) {
                quantity = rs.getInt(1);
            }
        } catch (SQLException ex) {
            System.out.println("Error in shipNow:" + ex);
            ex.printStackTrace();
        }
        DBUtil.closeResultSet(rs);
        DBUtil.closeStatement(ps);
        return quantity;
    }
}
