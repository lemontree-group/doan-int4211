const express = require('express');
const cors = require('cors');

const authRoutes = require('./routes/auth.routes');
const healthRoutes = require('./routes/health.routes');
const menuRoutes = require('./routes/menu.routes');
const registrationRoutes = require('./routes/registration.routes');
const receiptRoutes = require('./routes/receipt.routes');
const adminAccountRoutes = require('./routes/adminAccount.routes');
const adminMenuRoutes = require('./routes/adminMenu.routes');
const adminFactoryRoutes = require('./routes/adminFactory.routes');
const adminShiftRoutes = require('./routes/adminShift.routes');
const adminDishRoutes = require('./routes/adminDish.routes');
const adminNormRoutes = require('./routes/adminNorm.routes');
const reportRoutes = require('./routes/report.routes');
const feedbackRoutes = require('./routes/feedback.routes');
const reviewRoutes = require('./routes/review.routes');
const notificationRoutes = require('./routes/notification.routes');



const notFound = require('./middleware/notFound');
const errorHandler = require('./middleware/errorHandler');

const app = express();

// Middleware cơ bản
app.use(cors());
app.use(express.json());

// API kiểm tra trạng thái Backend
app.get('/api/health', (req, res) => {
    res.json({
        success: true,
        message: 'Backend API is running'
    });
});

// API xác thực
app.use('/api/auth', authRoutes);

// API quản lý thực đơn
app.use('/api/menus', menuRoutes);

// API quản lý đăng ký
app.use('/api/registrations', registrationRoutes);

// API quản lý phiếu
app.use('/api/receipts', receiptRoutes);

// API quản lý tài khoản (quyền admin)
app.use('/api/admin/accounts', adminAccountRoutes);

// API quản lý thực đơn (quyền admin)
app.use('/api/admin/menus', adminMenuRoutes);

// API quản lý nhà máy (quyền admin)
app.use('/api/admin/factories', adminFactoryRoutes);

// API quản lý ca ăn (quyền admin)
app.use('/api/admin/shifts', adminShiftRoutes);

// API quản lý món ăn (quyền admin)
app.use('/api/admin/dishes', adminDishRoutes);

// API quản lý định mức (quyền admin)
app.use('/api/admin/norms', adminNormRoutes);




// Xử lý đường dẫn không tồn tại
// API báo cáo và tổng hợp nguyên liệu
app.use('/api/reports', reportRoutes);

// API đánh giá món ăn
app.use('/api/reviews', reviewRoutes);

app.use('/api/feedback', feedbackRoutes);
// API thông báo dùng chung cho công nhân và app quản trị
app.use('/api/notifications', notificationRoutes);
app.use('/api/thong-bao', notificationRoutes);

app.use(notFound);

// Xử lý lỗi
app.use(errorHandler);

module.exports = app;