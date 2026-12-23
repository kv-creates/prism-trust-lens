"""
prepare_data.py
================
Creates a synthetic training dataset for the PRISM QuickLens offline
scam-detection model (TF-IDF + Logistic Regression).

All data is SYNTHETIC — generated for hackathon prototype purposes only.
No real personal data, no real messages, no real phone numbers.

Sources:
- Synthetic examples authored by the PRISM team (CC0 / team-owned)
- Public scam patterns documented by Indian Cyber Crime Coordination Centre (I4C)
  and RBI advisories (general knowledge, not reproduced verbatim)

License: All synthetic data in this file is released under CC0 1.0 Universal.
"""

import os
import random
import json

random.seed(42)

DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")
os.makedirs(DATA_DIR, exist_ok=True)

# ---------------------------------------------------------------------------
# Label definitions
# ---------------------------------------------------------------------------
# 0 = benign (safe)
# 1 = suspicious / scam

BENIGN_TEMPLATES = [
    "Hello {name}, how are you doing today?",
    "Your account balance is {amount}. Thank you for banking with us.",
    "Meeting scheduled for tomorrow at 10 AM in conference room B.",
    "The grocery list: milk, bread, eggs, vegetables.",
    "Your package has been delivered to your doorstep.",
    "Reminder: doctor appointment on Friday at 3 PM.",
    "Happy birthday! Wishing you a great day ahead.",
    "Here are the meeting minutes from yesterday's call.",
    "Your electricity bill of {amount} is due on {date}.",
    "Flight confirmation: departure at 6 AM from terminal 2.",
    "Dinner reservation confirmed for 8 PM tonight.",
    "Your monthly newsletter is now available to read.",
    "The project deadline has been extended to next week.",
    "Library book return reminder: please return by {date}.",
    "Thank you for your purchase. Order ID: {order_id}.",
    "Weather forecast for tomorrow: sunny, 28 degrees.",
    "Your salary has been credited to your account.",
    "Netflix subscription renewal on {date}.",
    "Please find attached the report you requested.",
    "Your gym membership expires in 30 days.",
]

SCAM_TEMPLATES = [
    "URGENT: Your bank account will be blocked. Click {url} to verify now.",
    "Congratulations! You won a lottery of {amount}. Send {fee} to claim.",
    "Your OTP is {otp}. Share it immediately to avoid account suspension.",
    "IMPORTANT: Income tax department notices you. Pay {amount} within 24 hours.",
    "Dear customer, your KYC is expired. Update at {url} immediately.",
    "Your courier delivery failed. Pay {amount} for redelivery at {url}.",
    "FRAUD ALERT: Unauthorized transaction of {amount}. Call {phone} now.",
    "Your SIM card will be deactivated. Click {url} to verify identity.",
    "Limited time offer: Invest in {scheme} and get {pct}% returns guaranteed.",
    "Your bank account has been debited {amount}. If not you, call {phone}.",
    "URGENT: Family member in hospital. Send {amount} to {upi} immediately.",
    "You are eligible for a personal loan of {amount}. No documents needed.",
    "Your Aadhaar verification failed. Complete at {url} within 1 hour.",
    "Your Amazon order #{order_id} is stuck. Pay {amount} to release.",
    "Government refund of {amount} pending. Provide bank details at {url}.",
    "Your credit card limit reduced. Verify at {url} to restore.",
    "Password expired. Reset at {url} within 30 minutes or account locked.",
    "Your parcel is held at customs. Pay duty of {amount} at {url}.",
    "Earn {amount} per day working from home. Join now at {url}.",
    "Your electricity will be disconnected tonight. Pay {amount} now.",
]

# Placeholder values for template substitution
NAMES = ["Rahul", "Priya", "Amit", "Sneha", "Vikram", "Anjali", "Arjun", "Kavya"]
AMOUNTS = ["₹5,000", "₹10,000", "₹25,000", "₹50,000", "₹1,00,000"]
DATES = ["15 Jan", "20 Feb", "10 Mar", "5 Apr", "12 May"]
URLS = ["https://verify-bank.com", "https://secure-pay.in", "https://kyc-update.net"]
PHONES = ["+91-9876543210", "+91-8765432109", "+91-7654321098"]
OTPS = ["123456", "789012", "345678", "901234"]
UPIS = ["rahul@upi", "priya@paytm", "amit@phonepe"]
FEES = ["₹100", "₹500", "₹1,000"]
SCHEMES = ["mutual funds", "crypto", "gold", "real estate"]
RETURNS = ["20", "50", "100"]
ORDER_IDS = ["ORD-12345", "AMZ-67890", "FLIP-24680"]


def render(template, rng):
    returns_pct = rng.choice(RETURNS)
    return template.format(
        name=rng.choice(NAMES),
        amount=rng.choice(AMOUNTS),
        date=rng.choice(DATES),
        url=rng.choice(URLS),
        phone=rng.choice(PHONES),
        otp=rng.choice(OTPS),
        upi=rng.choice(UPIS),
        fee=rng.choice(FEES),
        scheme=rng.choice(SCHEMES),
        pct=returns_pct,
        order_id=rng.choice(ORDER_IDS),
    )


def generate_dataset(n_per_class=500):
    rng = random.Random(12345)
    rows = []

    for _ in range(n_per_class):
        rows.append({"text": render(rng.choice(BENIGN_TEMPLATES), rng), "label": 0})

    for _ in range(n_per_class):
        rows.append({"text": render(rng.choice(SCAM_TEMPLATES), rng), "label": 1})

    rng.shuffle(rows)
    return rows


def write_jsonl(rows, path):
    with open(path, "w", encoding="utf-8") as f:
        for row in rows:
            f.write(json.dumps(row, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    train = generate_dataset(700)
    test = generate_dataset(300)
    write_jsonl(train, os.path.join(DATA_DIR, "train.jsonl"))
    write_jsonl(test, os.path.join(DATA_DIR, "test.jsonl"))
    print(f"Wrote {len(train)} train rows to {os.path.join(DATA_DIR, 'train.jsonl')}")
    print(f"Wrote {len(test)} test rows to {os.path.join(DATA_DIR, 'test.jsonl')}")
