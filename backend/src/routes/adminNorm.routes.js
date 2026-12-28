const express = require('express');
const router = express.Router();

const adminNormController = require('../controllers/adminNorm.controller');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/auth.middleware');

router.use(authenticateToken);

// Quản lý định mức: chỉ quản trị hệ thống được CRUD.
router.use(authorizeRoles('QUAN_TRI_HE_THONG'));

router.get('/', adminNormController.getNorms);
router.get('/:monAnId', adminNormController.getNormsByDishId);
router.post('/', adminNormController.createNorm);
router.put('/:monAnId/:nguyenLieu', adminNormController.updateNorm);
router.delete('/:monAnId/:nguyenLieu', adminNormController.deleteNorm);

module.exports = router;