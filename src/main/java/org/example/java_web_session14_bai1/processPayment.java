package org.example.java_web_session14_bai1;

import org.hibernate.Session;
import org.hibernate.Transaction;

public void processPayment(Long orderId, Long walletId, double totalAmount) {
    Session session = HibernateUtils.getSessionFactory().openSession();
    Transaction tx = null;

    try {
        // 1. Bắt đầu transaction
        tx = session.beginTransaction();

        // 2. Lấy Order
        Order order = session.get(Order.class, orderId);
        order.setStatus("PAID");
        session.update(order);

        // 3. Giả lập lỗi
        if (true) throw new RuntimeException("Kết nối đến cổng thanh toán thất bại!");

        // 4. Trừ tiền
        Wallet wallet = session.get(Wallet.class, walletId);

        if (wallet.getBalance() < totalAmount) {
            throw new RuntimeException("Không đủ tiền!");
        }

        wallet.setBalance(wallet.getBalance() - totalAmount);
        session.update(wallet);

        // 5. Commit nếu OK
        tx.commit();

    } catch (Exception e) {
        System.out.println("Lỗi hệ thống: " + e.getMessage());

        // 6. Rollback nếu lỗi
        if (tx != null) {
            tx.rollback();
        }

    } finally {
        session.close();
    }
}

//đoạn code này không hề có Transaction.
//Điều đó dẫn tới vấn đề:
//Luồng chạy thực tế
//session.get(Order...) → lấy Order
//order.setStatus("PAID")
//session.update(order)
// -> Hibernate đánh dấu dirty (chuẩn bị UPDATE)
//Gặp lỗi: throw new RuntimeException(...)
//Bắt exception -> chỉ println, không rollback
//session.close()

// Kết quả:
//UPDATE Order đã bị đẩy xuống DB
//Wallet chưa kịp trừ tiền
// -> Sinh ra dữ liệu sai: Order = PAID nhưng tiền chưa trừ

//Thiếu toàn bộ cơ chế Transaction:
// Không có beginTransaction()
//Không có commit()
//Không có rollback()

//Hibernate có cơ chế:
//Auto flush khi:
//query
//close session
//hoặc context yêu cầu
//-> không commit rõ ràng, DB vẫn có thể bị update từng phần
// -> vi phạm nguyên tắc ACID – Atomicity
// -> “Hoặc cả 2 thành công, hoặc cả 2 thất bại”