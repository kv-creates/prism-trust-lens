"""
prepare_data.py
===============
Creates a single synthetic dataset for the PRISM QuickLens offline
scam-detection model (TF-IDF + Logistic Regression), then splits it
once into train/test to prevent duplicate leakage across splits.

All data is SYNTHETIC — generated for hackathon prototype purposes only.
No real personal data, no real messages, no real phone numbers.

Dataset limitations:
- All examples are synthetically generated from templates.
- Real-world scam messages may use different phrasing, languages, or
  obfuscation techniques not captured here.
- Hindi and Marathi are NOT supported by this model (tokenisation is
  English-only). Language support claims must be validated separately.
- Class balance is synthetic and may not reflect real-world prevalence.

Sources:
- Synthetic examples authored by the PRISM team (CC0 / team-owned)
- Public scam patterns documented by Indian Cyber Crime Coordination Centre (I4C)
  and RBI advisories (general knowledge, not reproduced verbatim)

License: All synthetic data in this file is released under CC0 1.0 Universal.
"""

import os
import random
import sys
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
    "Your Spotify playlist has been updated with new songs.",
    "The library book you reserved is available for pickup.",
    "Your dental appointment is confirmed for next Tuesday.",
    "Weekly team sync notes are available in the shared drive.",
    "Your mobile data plan renews on the 15th of this month.",
    "Thank you for completing the customer satisfaction survey.",
    "Your train ticket from Mumbai to Delhi is confirmed.",
    "The weather app has a new update available for download.",
    "Your electricity meter reading has been recorded successfully.",
    "Welcome to the community gardening club newsletter.",
    "Your online course module 3 is now available to watch.",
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
    "Your Netflix account is suspended. Update payment at {url}.",
    "Your PayPal transaction of {amount} is under review. Click {url}.",
    "WhatsApp Gold upgrade available. Download now at {url}.",
    "Your EPF balance withdrawal is pending. Submit form at {url}.",
    "IRS notice: You owe back taxes. Pay immediately at {url}.",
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
PCTS = ["20", "50", "100"]
ORDER_IDS = ["ORD-12345", "AMZ-67890", "FLIP-24680"]


def render(template, rng):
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
        pct=rng.choice(PCTS),
        order_id=rng.choice(ORDER_IDS),
    )


def generate_all_rows(rng):
    """Generate all rows from both benign and scam templates."""
    rows = []
    seen_texts = set()
    # Track which template was used for each row (for group separation)
    for i in range(len(BENIGN_TEMPLATES)):
        for _ in range(10):  # 10 variations per template
            text = render(BENIGN_TEMPLATES[i], rng)
            if text not in seen_texts:
                seen_texts.add(text)
                rows.append({"text": text, "label": 0, "template_id": f"benign_{i}"})
    for i in range(len(SCAM_TEMPLATES)):
        for _ in range(10):  # 10 variations per template
            text = render(SCAM_TEMPLATES[i], rng)
            if text not in seen_texts:
                seen_texts.add(text)
                rows.append({"text": text, "label": 1, "template_id": f"scam_{i}"})
    return rows


def write_jsonl(rows, path):
    with open(path, "w", encoding="utf-8") as f:
        for row in rows:
            f.write(json.dumps(row, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    rng = random.Random(12345)
    all_rows = generate_all_rows(rng)
    rng.shuffle(all_rows)

    # Template-group split: all variations of the same template go to
    # either train or test, preventing leakage through shared phrasing.
    benign_templates = sorted({r["template_id"] for r in all_rows if r["label"] == 0})
    scam_templates = sorted({r["template_id"] for r in all_rows if r["label"] == 1})

    rng.shuffle(benign_templates)
    rng.shuffle(scam_templates)

    benign_split = int(len(benign_templates) * 0.7)
    scam_split = int(len(scam_templates) * 0.7)

    train_template_ids = set(benign_templates[:benign_split] + scam_templates[:scam_split])
    test_template_ids = set(benign_templates[benign_split:] + scam_templates[scam_split:])

    train_rows = [r for r in all_rows if r["template_id"] in train_template_ids]
    test_rows = [r for r in all_rows if r["template_id"] in test_template_ids]

    # Remove template_id before writing (internal only)
    for row in train_rows:
        row.pop("template_id", None)
    for row in test_rows:
        row.pop("template_id", None)

    # Verify no exact duplicate text between train and test
    train_texts = {r["text"] for r in train_rows}
    test_texts = {r["text"] for r in test_rows}
    overlap = train_texts & test_texts
    if overlap:
        print(f"WARNING: {len(overlap)} exact duplicate texts found between train and test!", file=sys.stderr)

    write_jsonl(train_rows, os.path.join(DATA_DIR, "train.jsonl"))
    write_jsonl(test_rows, os.path.join(DATA_DIR, "test.jsonl"))
    print(f"Wrote {len(train_rows)} train rows to {os.path.join(DATA_DIR, 'train.jsonl')}")
    print(f"Wrote {len(test_rows)} test rows to {os.path.join(DATA_DIR, 'test.jsonl')}")
    print(f"Benign train: {sum(1 for r in train_rows if r['label'] == 0)}")
    print(f"Scam train:   {sum(1 for r in train_rows if r['label'] == 1)}")
    print(f"Benign test:  {sum(1 for r in test_rows if r['label'] == 0)}")
    print(f"Scam test:    {sum(1 for r in test_rows if r['label'] == 1)}")
