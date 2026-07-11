const express = require('express');
const router = express.Router();
const {
  createReturn, getMyReturns, getAllReturns, updateReturnStatus
} = require('../controllers/returnController');
const { protect } = require('../middleware/auth');
const { adminOnly } = require('../middleware/admin');

router.post('/', protect, createReturn);
router.get('/mine', protect, getMyReturns);
router.get('/', protect, adminOnly, getAllReturns);
router.put('/:id', protect, adminOnly, updateReturnStatus);

module.exports = router;
