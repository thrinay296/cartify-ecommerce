const mongoose = require('mongoose');

const orderItemSchema = new mongoose.Schema({
  product: { type: mongoose.Schema.Types.ObjectId, ref: 'Product', required: true },
  name: String,
  image: String,
  price: Number,
  quantity: Number
}, { _id: true });

const statusHistorySchema = new mongoose.Schema({
  status: String,
  note: String,
  date: { type: Date, default: Date.now }
}, { _id: false });

const paymentSchema = new mongoose.Schema({
  method: { type: String, enum: ['cod', 'card', 'upi'], default: 'cod' },
  status: { type: String, enum: ['pending', 'paid', 'failed'], default: 'pending' },
  transactionId: { type: String, default: null }
}, { _id: false });

const orderSchema = new mongoose.Schema({
  user: { type: mongoose.Schema.Types.ObjectId, ref: 'User', required: true },
  order_items: [orderItemSchema],
  shippingAddress: {
    fullName: String,
    phone: String,
    line1: String,
    line2: String,
    city: String,
    state: String,
    postalCode: String,
    country: String
  },
  coupon: {
    code: { type: String, default: null },
    discountAmount: { type: Number, default: 0 }
  },
  itemsPrice: { type: Number, required: true },
  shippingPrice: { type: Number, required: true, default: 0 },
  totalPrice: { type: Number, required: true },
  payment: paymentSchema,
  status: {
    type: String,
    enum: ['pending', 'processing', 'shipped', 'delivered', 'cancelled'],
    default: 'pending'
  },
  status_history: [statusHistorySchema]
}, { timestamps: true });

module.exports = mongoose.model('Order', orderSchema);
