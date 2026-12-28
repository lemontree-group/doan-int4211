const express = require('express');
const router = express.Router();

const adminDishController = require('../controllers/adminDish.controller');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

// Danh mục món ăn dùng chung: chỉ quản trị hệ thống được CRUD.
router.use(
    authorizeRoles('QUAN_TRI_HE_THONG')
);

router.get('/', adminDishController.getDishes);
router.get('/:id', adminDishController.getDishById);
router.post('/', adminDishController.createDish);
router.put('/:id', adminDishController.updateDish);
router.delete('/:id', adminDishController.deleteDish);

module.exports = router;