let razorpayScript;

function loadRazorpay() {
  if (!razorpayScript) {
    razorpayScript = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.onload = resolve;
      script.onerror = () => {
        script.remove();
        razorpayScript = undefined;
        reject(new Error('Could not load Razorpay checkout'));
      };
      document.head.appendChild(script);
    });
  }
  return razorpayScript;
}

async function openTestCheckout(button) {
  const id = button.dataset.payOrder;
  const alert = document.getElementById('orders-alert');
  button.disabled = true;
  try {
    const order = await apiFetch('/payments/' + id + '/start', { method: 'POST', auth: true });
    await loadRazorpay();
    const checkout = new Razorpay({
      key: order.key,
      order_id: order.orderId,
      amount: order.amount,
      currency: order.currency,
      name: 'Cartify test checkout',
      handler: async result => {
        try {
          const verified = await apiFetch('/payments/' + id + '/confirm', {
            method: 'POST', auth: true,
            body: { paymentId: result.razorpay_payment_id, signature: result.razorpay_signature }
          });
          alert.textContent = verified.status === 'paid' ? 'Test payment captured.' : 'Payment is awaiting capture.';
          await loadOrders();
        } catch (error) {
          alert.textContent = error.message;
        } finally {
          button.disabled = false;
        }
      },
      modal: { ondismiss: () => { button.disabled = false; } }
    });
    checkout.on('payment.failed', () => { alert.textContent = 'Test payment failed. You can retry checkout.'; });
    checkout.open();
  } catch (error) {
    alert.textContent = error.message;
    button.disabled = false;
  }
}
