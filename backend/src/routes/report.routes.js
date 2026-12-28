const express = require('express');
const router = express.Router();

const reportController = require('../controllers/report.controller');

const {
    authenticateToken,
    requireStaff
} = require('../middleware/auth.middleware');

router.use(authenticateToken);
router.use(requireStaff);

router.get('/summary', reportController.getSummary);
router.get('/ingredients', reportController.getIngredientSummary);

module.exports = router;
