const express = require('express');
const router = express.Router();
const { getCart, syncCart, clearCart } = require('../controllers/cartController');
const { protect } = require('../middleware/auth');

router.get('/', protect, getCart);
router.put('/', protect, syncCart);
router.delete('/', protect, clearCart);

module.exports = router;
