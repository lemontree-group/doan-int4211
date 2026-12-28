const receiptService = require('../services/receipt.service');

const handleError = (res, error) => {
    console.error('Receipt API error:', error);

    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Đã xảy ra lỗi khi xử lý phiếu nhận suất ăn.'
    });
};

const lookupReceipt = async (req, res) => {
    try {
        const receipt = await receiptService.lookupReceipt(
            req.query.code,
            req.user.nha_may_id
        );

        return res.status(200).json({
            success: true,
            data: receipt
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const confirmReceipt = async (req, res) => {
    try {
        const registrationId = Number(req.params.id);

        if (!Number.isSafeInteger(registrationId) || registrationId <= 0) {
            return res.status(400).json({
                success: false,
                message: 'ID phiếu không hợp lệ.'
            });
        }

        const receipt = await receiptService.confirmReceipt(
            registrationId,
            req.user.nha_may_id,
            req.user.tai_khoan_id
        );

        return res.status(200).json({
            success: true,
            message: 'Xác nhận công nhân nhận suất ăn thành công.',
            data: receipt
        });
    } catch (error) {
        return handleError(res, error);
    }
};

const adjustReceiptConfirmation = async (req, res) => {
    try {
        const registrationId = Number(req.params.id);

        if (!Number.isSafeInteger(registrationId) || registrationId <= 0) {
            return res.status(400).json({
                success: false,
                message: 'ID phiếu không hợp lệ.'
            });
        }

        const receipt = await receiptService.adjustReceiptConfirmation(
            registrationId,
            req.user.nha_may_id,
            req.user.tai_khoan_id,
            req.body.reason
        );

        return res.status(200).json({
            success: true,
            message: 'Điều chỉnh xác nhận nhận suất ăn thành công.',
            data: receipt
        });
    } catch (error) {
        return handleError(res, error);
    }
};

module.exports = {
    lookupReceipt,
    confirmReceipt,
    adjustReceiptConfirmation
};
