/* English / Burmese switch for the signed-in pages (donor, requester, coordinator). Loaded last on each page.

   How it works: the pages are written in English. When Burmese is on, this file replaces any text that matches an
   entry below with the Burmese words, and keeps doing that for everything the pages add later (cards, messages,
   pop-ups). English is the key, so no page needed to change, and switching back restores the original text.
   Names, addresses and the words people type are never translated.

   Adding or fixing a translation: edit MY (whole sentences and words) or PATTERNS (sentences with numbers in them).
   Anything without an entry simply stays in English. */
(function () {
  const KEY = 'hearthlight_lang';
  let lang = 'en';
  try { lang = localStorage.getItem(KEY) === 'my' ? 'my' : 'en'; } catch (e) { /* not remembered, that is fine */ }

  const CAT = { Food: 'အစားအစာ', Water: 'ရေ', Medicine: 'ဆေးဝါး', Shelter: 'ခိုလှုံရာ', Clothing: 'အဝတ်အထည်' };
  const catAny = Object.keys(CAT).join('|');
  const catLower = Object.fromEntries(Object.entries(CAT).map(([k, v]) => [k.toLowerCase(), v]));

  /* ---------- whole words and sentences ---------- */
  const MY = {
    // navigation and page frame
    'My donations': 'ကျွန်ုပ်၏ လှူဒါန်းမှုများ', 'Offer a donation': 'လှူဒါန်းမည်', 'My requests': 'ကျွန်ုပ်၏ တောင်းဆိုမှုများ',
    'Ask for help': 'အကူအညီတောင်းမည်', 'Messages': 'မက်ဆေ့ချ်များ', 'Summary': 'အနှစ်ချုပ်', 'Sign out': 'ထွက်မည်',
    'Requests': 'တောင်းဆိုမှုများ', 'Donations': 'လှူဒါန်းမှုများ', 'Inventory': 'လက်ကျန်ပစ္စည်း', 'Dashboard': 'ဒက်ရှ်ဘုတ်',
    'Ledger': 'စာရင်းမှတ်တမ်း', 'View': 'ကြည့်ရှုမှု', 'Hide map': 'မြေပုံ ဝှက်မည်', 'Show map': 'မြေပုံ ပြမည်',
    'Needs help': 'အကူအညီလိုသူ', 'Giving': 'လှူဒါန်းသူ', 'Coordinator': 'ညှိနှိုင်းရေးမှူး', 'Donor': 'လှူဒါန်းသူ', 'Requester': 'တောင်းဆိုသူ',
    'Loading...': 'ခေတ္တစောင့်ပါ...', 'Close': 'ပိတ်မည်', 'Cancel': 'ပယ်ဖျက်မည်', 'Details': 'အသေးစိတ်', 'Search': 'ရှာမည်', 'Send': 'ပို့မည်',
    'English': 'English', 'Burmese': 'မြန်မာ', 'Other': 'အခြား',

    // sidebar stats
    'Your donations': 'သင့်လှူဒါန်းမှုများ', 'Items offered': 'လှူဒါန်းထားသော ပစ္စည်းများ', 'Your open requests': 'သင့်ဖွင့်ထားသော တောင်းဆိုမှုများ',
    'Delivered': 'ပို့ဆောင်ပြီး', 'Open requests': 'ဖွင့်ထားသော တောင်းဆိုမှုများ', 'Waiting for aid': 'အကူအညီ စောင့်ဆိုင်းနေသူများ', 'Items in stock': 'လက်ကျန်ပစ္စည်း',

    // donor page
    'Your donations': 'သင့်လှူဒါန်းမှုများ',
    'A coordinator confirms when your donation arrives. After that it joins our shared stock and is sent to verified requests, and every step is written in the open record.':
      'သင့်လှူဒါန်းမှု ရောက်ရှိကြောင်း ညှိနှိုင်းရေးမှူးက အတည်ပြုပါမည်။ ထို့နောက် ၎င်းသည် ဘုံလက်ကျန်ပစ္စည်းထဲသို့ ဝင်ပြီး အတည်ပြုပြီးသော တောင်းဆိုမှုများထံ ပို့ဆောင်ပါမည်။ အဆင့်တိုင်းကို ပွင့်လင်းမှတ်တမ်းတွင် ရေးသွင်းထားပါသည်။',
    'Tell us what you can give and where helpers can collect it.': 'သင်ဘာလှူနိုင်သည်နှင့် ကူညီသူများ ဘယ်နေရာမှ လာယူနိုင်သည်ကို ပြောပြပါ။',
    'What can you give?': 'ဘာကို လှူနိုင်ပါသလဲ။', 'How many?': 'ဘယ်လောက်လဲ။',
    'Where can helpers collect the items?': 'ကူညီသူများ ပစ္စည်းများကို ဘယ်နေရာမှ လာယူနိုင်ပါသလဲ။',
    'Use my location': 'ကျွန်ုပ်၏ တည်နေရာကို သုံးမည်', 'Or search for an address or place': 'သို့မဟုတ် လိပ်စာ၊ နေရာကို ရှာပါ',
    'e.g. Hledan Junction, Yangon': 'ဥပမာ - လှည်းတန်းလမ်းဆုံ၊ ရန်ကုန်',
    'Tap or click the map to place the pin.': 'မြေပုံပေါ်တွင် ထိပါ သို့မဟုတ် နှိပ်ပြီး တည်နေရာအမှတ်အသား ထားပါ။',
    'No location chosen yet.': 'တည်နေရာ မရွေးရသေးပါ။', 'Detected address': 'တွေ့ရှိသော လိပ်စာ', 'Address language': 'လိပ်စာ ဘာသာစကား',
    'Filled in when you choose a location (you can edit it)': 'တည်နေရာ ရွေးပြီးလျှင် အလိုအလျောက် ဖြည့်ပါမည် (ပြင်ဆင်နိုင်ပါသည်)',
    'Additional pickup details': 'လာယူရန် ထပ်ဆောင်း အသေးစိတ်', 'House number, floor, nearby landmark': 'အိမ်အမှတ်၊ အထပ်၊ အနီးရှိ အမှတ်အသား',
    'Add donation': 'လှူဒါန်းမှု ထည့်မည်', 'Thank you for giving': 'လှူဒါန်းမှုအတွက် ကျေးဇူးတင်ပါသည်',
    'Thank you for your donation and for helping people in need. Hearthlight will make sure your kindness reaches the people who need it. A coordinator confirms every gift when it arrives, and every step is written in our open record.':
      'သင်၏ လှူဒါန်းမှုနှင့် အကူအညီလိုအပ်သူများကို ကူညီခြင်းအတွက် ကျေးဇူးတင်ပါသည်။ သင့်ကြင်နာမှု လိုအပ်သူများထံ ရောက်ရှိစေရန် Hearthlight က ဆောင်ရွက်ပေးပါမည်။ လက်ဆောင်တိုင်း ရောက်ရှိသည့်အခါ ညှိနှိုင်းရေးမှူးက အတည်ပြုပြီး အဆင့်တိုင်းကို ကျွန်ုပ်တို့၏ ပွင့်လင်းမှတ်တမ်းတွင် ရေးသွင်းထားပါသည်။',
    'See my donations': 'ကျွန်ုပ်၏ လှူဒါန်းမှုများ ကြည့်မည်', 'You have not offered anything yet.': 'သင် မည်သည့်အရာမျှ မလှူဒါန်းရသေးပါ။',

    // requester page
    'Your requests': 'သင့်တောင်းဆိုမှုများ',
    'A coordinator checks each request before helpers are matched. You can cancel until it is matched.':
      'ကူညီသူများနှင့် မချိတ်ဆက်မီ ညှိနှိုင်းရေးမှူးက တောင်းဆိုမှုတိုင်းကို စစ်ဆေးပါမည်။ ချိတ်ဆက်မပေးမီအထိ ပယ်ဖျက်နိုင်ပါသည်။',
    'Tell us what you need and where helpers should bring it.': 'သင်လိုအပ်သည့်အရာနှင့် ကူညီသူများ ဘယ်နေရာသို့ ယူလာရမည်ကို ပြောပြပါ။',
    'What happened?': 'ဘာဖြစ်ခဲ့ပါသလဲ။', 'Flood': 'ရေကြီးမှု', 'Earthquake': 'ငလျင်', 'Fire': 'မီးလောင်မှု', 'Storm': 'မုန်တိုင်း',
    'Ongoing hardship': 'ဆက်လက်ကြုံတွေ့နေရသော အခက်အခဲ', 'How many people?': 'လူဘယ်နှစ်ယောက်လဲ။',
    'For ongoing hardship such as poverty or job loss, choose "Ongoing hardship". Count everyone who will use what you ask for, for example a family of 5.':
      'ဆင်းရဲမွဲတေမှု သို့မဟုတ် အလုပ်ဆုံးရှုံးမှုကဲ့သို့ ဆက်လက်ကြုံတွေ့နေရသော အခက်အခဲအတွက် “ဆက်လက်ကြုံတွေ့နေရသော အခက်အခဲ” ကို ရွေးပါ။ သင်တောင်းသောပစ္စည်းကို သုံးမည့် လူအားလုံးကို ရေတွက်ပါ၊ ဥပမာ - 5 ဦးပါသော မိသားစု။',
    'What do you need?': 'ဘာလိုအပ်ပါသလဲ။', 'Urgency:': 'အရေးပေါ်မှု -', 'of 5 (5 = critical)': '/ 5 (5 = အလွန်အရေးပေါ်)',
    'Where do the helpers need to go?': 'ကူညီသူများ ဘယ်နေရာသို့ သွားရမည်နည်း။', 'Additional details for helpers': 'ကူညီသူများအတွက် ထပ်ဆောင်း အသေးစိတ်',
    'Send request': 'တောင်းဆိုမှု ပို့မည်', 'You have not asked for help yet.': 'သင် အကူအညီ မတောင်းဆိုရသေးပါ။',
    'Cancel request': 'တောင်းဆိုမှု ပယ်ဖျက်မည်',
    'Request sent. A coordinator will check it soon.': 'တောင်းဆိုမှု ပို့ပြီးပါပြီ။ ညှိနှိုင်းရေးမှူးက မကြာမီ စစ်ဆေးပါမည်။',
    'Please say how many people this is for (at least 1).': 'လူဘယ်နှစ်ယောက်အတွက်လဲ ပြောပေးပါ (အနည်းဆုံး 1)။',

    // chat
    'Chat with a coordinator': 'ညှိနှိုင်းရေးမှူးနှင့် စကားပြောရန်',
    'Ask a question or share an update. Only the coordinators can read this chat, and they will reply here.':
      'မေးခွန်းမေးပါ သို့မဟုတ် သတင်းပို့ပါ။ ဤစကားပြောခန်းကို ညှိနှိုင်းရေးမှူးများသာ ဖတ်နိုင်ပြီး ဤနေရာတွင် ပြန်ကြားပါမည်။',
    'Your message': 'သင့်မက်ဆေ့ချ်', 'Write a message...': 'မက်ဆေ့ချ် ရေးပါ...',
    'No messages yet. Ask a question or share an update, and a coordinator will reply here.': 'မက်ဆေ့ချ် မရှိသေးပါ။ မေးခွန်းမေးပါ သို့မဟုတ် သတင်းပို့ပါ၊ ညှိနှိုင်းရေးမှူးက ဤနေရာတွင် ပြန်ကြားပါမည်။',
    'No messages yet. Write the first one below.': 'မက်ဆေ့ချ် မရှိသေးပါ။ ပထမဆုံးတစ်စောင်ကို အောက်တွင် ရေးပါ။',
    'No messages yet': 'မက်ဆေ့ချ် မရှိသေးပါ', 'Conversation': 'စကားပြောခန်း', 'Conversations': 'စကားပြောခန်းများ',
    'No donors or requesters have signed up yet.': 'လှူဒါန်းသူ သို့မဟုတ် တောင်းဆိုသူ အကောင့်ဖွင့်ထားခြင်း မရှိသေးပါ။',
    'Chat with donors and requesters. They can only talk to coordinators, never to each other.':
      'လှူဒါန်းသူများနှင့် တောင်းဆိုသူများနှင့် စကားပြောပါ။ သူတို့သည် ညှိနှိုင်းရေးမှူးများနှင့်သာ ပြောနိုင်ပြီး အချင်းချင်း မပြောနိုင်ပါ။',
    'Pick a conversation': 'စကားပြောခန်းတစ်ခု ရွေးပါ', 'Choose a donor or requester on the left.': 'ဘယ်ဘက်မှ လှူဒါန်းသူ သို့မဟုတ် တောင်းဆိုသူကို ရွေးပါ။',
    'Message this person': 'ဤသူအား မက်ဆေ့ချ်ပို့မည်',

    // statuses, labels, cards
    'Submitted': 'တင်သွင်းပြီး', 'Verified': 'အတည်ပြုပြီး', 'Aid sent': 'အကူအညီ ပို့ပြီး', 'In transit': 'ပို့ဆောင်နေဆဲ', 'Rejected': 'ပယ်ချခံရ',
    'Cancelled': 'ပယ်ဖျက်ပြီး', 'Offered': 'လှူဒါန်းထားသည်', 'Received': 'လက်ခံရရှိပြီး', 'Not received': 'မရောက်ရှိ', 'Ongoing_hardship': 'ဆက်လက်ကြုံတွေ့နေရသော အခက်အခဲ',
    'Verify': 'အတည်ပြုမည်', 'Reject': 'ပယ်ချမည်', 'Send aid': 'အကူအညီ ပို့မည်', 'Start delivery': 'ပို့ဆောင်မှု စတင်မည်',
    'Mark delivered': 'ပို့ဆောင်ပြီးဟု မှတ်မည်', 'Confirm arrival': 'ရောက်ရှိကြောင်း အတည်ပြုမည်', 'Not received ': 'မရောက်ရှိ', 'Add to stock': 'လက်ကျန်သို့ ထည့်မည်',
    'Waiting for a coordinator to confirm it arrived.': 'ရောက်ရှိကြောင်း ညှိနှိုင်းရေးမှူး အတည်ပြုရန် စောင့်ဆိုင်းနေပါသည်။',
    'Show requests for': 'ဤအခြေအနေအတွက် တောင်းဆိုမှုများ ပြပါ', 'Other requests': 'အခြား တောင်းဆိုမှုများ',
    'Verified requests, most urgent and longest-waiting first. Press Send aid to take items out of stock.':
      'အတည်ပြုပြီး တောင်းဆိုမှုများကို အရေးပေါ်ဆုံးနှင့် အကြာဆုံးစောင့်နေရသူ အရင်စီထားသည်။ “အကူအညီ ပို့မည်” ကို နှိပ်လျှင် ပစ္စည်းများ လက်ကျန်မှ ထွက်သွားပါမည်။',
    'No verified requests waiting.': 'စောင့်ဆိုင်းနေသော အတည်ပြုပြီး တောင်းဆိုမှု မရှိပါ။', 'None.': 'မရှိပါ။', 'No donations yet.': 'လှူဒါန်းမှု မရှိသေးပါ။',
    'Donations on offer': 'လှူဒါန်းထားသော ပစ္စည်းများ',
    'Everything donors have offered, newest first. Press Confirm arrival when the goods reach you. Only then do they count as stock.':
      'လှူဒါန်းသူများ လှူထားသမျှကို အသစ်ဆုံးအရင် ပြထားသည်။ ပစ္စည်းများ ရောက်လာသည့်အခါ “ရောက်ရှိကြောင်း အတည်ပြုမည်” ကို နှိပ်ပါ။ ထိုအခါမှသာ လက်ကျန်ပစ္စည်းအဖြစ် ရေတွက်ပါမည်။',
    'Stock on hand': 'လက်ကျန်ပစ္စည်း',
    'Donations that have arrived, minus aid already sent. Stock is shared by category, and it is worked out from the records, never typed in.':
      'ရောက်ရှိပြီးသော လှူဒါန်းမှုများမှ ပို့ပြီးသော အကူအညီကို နှုတ်ထားသည်။ လက်ကျန်ကို အမျိုးအစားအလိုက် မျှဝေသုံးပြီး မှတ်တမ်းမှ တွက်ချက်ပါသည်၊ လက်ဖြင့် မရိုက်ထည့်ပါ။',
    'Recent stock movements': 'လတ်တလော ပစ္စည်းအဝင်အထွက်', 'No stock movements yet.': 'ပစ္စည်းအဝင်အထွက် မရှိသေးပါ။',
    'Stock agrees with the ledger.': 'လက်ကျန်သည် စာရင်းမှတ်တမ်းနှင့် ကိုက်ညီပါသည်။',
    'Stock and the ledger do not agree. Please check the ledger.': 'လက်ကျန်နှင့် စာရင်းမှတ်တမ်း မကိုက်ညီပါ။ စာရင်းမှတ်တမ်းကို စစ်ဆေးပါ။',
    'Open record': 'ပွင့်လင်းမှတ်တမ်း',
    'Every change is written here. Each entry stores the fingerprint of the one before it, so edits to old entries can be detected.':
      'ပြောင်းလဲမှုတိုင်းကို ဤနေရာတွင် ရေးသွင်းထားသည်။ မှတ်တမ်းတစ်ခုစီသည် ၎င်းရှေ့မှတ်တမ်း၏ လက်ဗွေကို သိမ်းထားသောကြောင့် အဟောင်းများကို ပြင်ပါက သိရှိနိုင်ပါသည်။',
    'Verify ledger integrity': 'မှတ်တမ်း မှန်ကန်မှု စစ်ဆေးမည်', 'Latest entries': 'နောက်ဆုံး မှတ်တမ်းများ',
    'Aid request (bigger = more urgent)': 'အကူအညီတောင်းဆိုမှု (ကြီးလေ အရေးပေါ်လေ)', 'Donation': 'လှူဒါန်းမှု', 'Selected request': 'ရွေးထားသော တောင်းဆိုမှု',

    // dashboard
    'A live summary, worked out from the requests, the stock and the ledger each time you open it.':
      'တောင်းဆိုမှုများ၊ လက်ကျန်ပစ္စည်းနှင့် စာရင်းမှတ်တမ်းမှ ဖွင့်တိုင်း တွက်ချက်ပြသသော လက်တွေ့ အနှစ်ချုပ်။',
    'People waiting': 'စောင့်နေသူများ', 'People reached': 'အကူအညီ ရရှိသူများ', 'Time to first aid': 'ပထမဆုံး အကူအညီရရှိချိန်',
    'Time to delivery': 'ပို့ဆောင်ပြီးစီးချိန်', 'In submitted or verified requests': 'တင်သွင်းပြီး သို့မဟုတ် အတည်ပြုပြီး တောင်းဆိုမှုများတွင်',
    'No data yet': 'အချက်အလက် မရှိသေးပါ', 'No aid sent yet': 'အကူအညီ မပို့ရသေးပါ', 'Nothing delivered yet': 'ပို့ဆောင်ပြီးစီးမှု မရှိသေးပါ',
    'Stock by category': 'အမျိုးအစားအလိုက် လက်ကျန်', 'Requests by situation': 'အခြေအနေအလိုက် တောင်းဆိုမှုများ', 'Requests by status': 'အခြေအနေအဆင့်အလိုက် တောင်းဆိုမှုများ',
    'New requests per day': 'တစ်ရက်လျှင် တောင်းဆိုမှုအသစ်များ', 'In stock': 'လက်ကျန်', 'Sent out': 'ပို့ပြီး', 'Numbers: in stock / received': 'ကိန်းဂဏန်း - လက်ကျန် / လက်ခံရရှိ',

    // details panel
    'Who to contact': 'ဆက်သွယ်ရန်သူ', 'Name': 'အမည်', 'Phone': 'ဖုန်း', 'Email': 'အီးမေးလ်', 'Copy': 'ကူးယူမည်', 'Copy all details': 'အသေးစိတ်အားလုံး ကူးယူမည်',
    'Show on map': 'မြေပုံတွင် ပြမည်', 'The request': 'တောင်းဆိုမှု', 'The donation': 'လှူဒါန်းမှု', 'Category': 'အမျိုးအစား', 'Needed': 'လိုအပ်သည်', 'Sent so far': 'ယခုထိ ပို့ပြီး',
    'Urgency': 'အရေးပေါ်မှု', 'Situation': 'အခြေအနေ', 'People affected': 'ထိခိုက်သူများ', 'Status': 'အခြေအနေ', 'Requested': 'တောင်းဆိုသည့်ရက်', 'Address': 'လိပ်စာ',
    'Location': 'တည်နေရာ', 'Open in Google Maps': 'Google Maps တွင် ဖွင့်မည်', 'Worth knowing': 'သိထားသင့်သည်များ', 'Contact checks': 'ဆက်သွယ်စစ်ဆေးမှုများ',
    'Confirmed by phone': 'ဖုန်းဖြင့် အတည်ပြုပြီး', 'No answer': 'ဖုန်းမကိုင်ပါ', 'Looks suspicious': 'သံသယဖြစ်ဖွယ်ရှိသည်', 'Just a note': 'မှတ်ချက်သာ', 'Note': 'မှတ်ချက်',
    'Note (optional)': 'မှတ်ချက် (မဖြည့်လည်းရသည်)', 'Save check': 'စစ်ဆေးမှု သိမ်းမည်', 'Next step': 'နောက်အဆင့်', 'Where it goes': 'ဘယ်ကိုသွားမလဲ',
    'Nothing sent yet.': 'မည်သည့်အရာမျှ မပို့ရသေးပါ။', 'No contact checks recorded yet.': 'ဆက်သွယ်စစ်ဆေးမှု မှတ်တမ်း မရှိသေးပါ။',
    'After you call, record what happened. Verifying a request with no confirmed check will ask you to confirm first.':
      'ဖုန်းခေါ်ပြီးနောက် ဖြစ်ပျက်ချက်ကို မှတ်တမ်းတင်ပါ။ အတည်ပြုထားသော စစ်ဆေးမှု မရှိဘဲ တောင်းဆိုမှုကို အတည်ပြုပါက အရင်မေးပါမည်။',
    'Donations go into the shared stock (see the Inventory tab), not to one request.': 'လှူဒါန်းမှုများသည် တောင်းဆိုမှုတစ်ခုထံ မသွားဘဲ ဘုံလက်ကျန်ထဲသို့ ဝင်ပါသည် (လက်ကျန်ပစ္စည်းတက်ဘ်ကို ကြည့်ပါ)။',
    'No phone number on file': 'ဖုန်းနံပါတ် မရှိပါ', 'Several requests cancelled or rejected': 'တောင်းဆိုမှုအများအပြား ပယ်ဖျက် သို့မဟုတ် ပယ်ချခံထားရသည်',
    'Returned': 'ပြန်သွင်းပြီး', 'Sent': 'ပို့ပြီး', 'Unknown': 'မသိရ', 'Contact check saved.': 'ဆက်သွယ်စစ်ဆေးမှု သိမ်းပြီးပါပြီ။',

    // send-aid / confirm-arrival pop-ups
    'Nothing more is needed for this request. (Leave this off to send the rest in a later shipment.)': 'ဤတောင်းဆိုမှုအတွက် ထပ်မလိုတော့ပါ။ (ကျန်သည်ကို နောက်တစ်ကြိမ် ပို့လိုပါက မမှတ်ပါနှင့်။)',
    'This adds the items to stock and writes the ledger. If the donor never brought it, choose Not received.': 'ဤအရာက ပစ္စည်းများကို လက်ကျန်သို့ ထည့်ပြီး စာရင်းမှတ်တမ်းတွင် ရေးသွင်းပါမည်။ လှူဒါန်းသူ မယူလာခဲ့ပါက “မရောက်ရှိ” ကို ရွေးပါ။',
    'Stock updated and recorded in the ledger.': 'လက်ကျန် ပြင်ဆင်ပြီး စာရင်းမှတ်တမ်းတွင် ရေးသွင်းပြီးပါပြီ။',
    'Enter how many to send (at least 1).': 'ပို့မည့်အရေအတွက် ထည့်ပါ (အနည်းဆုံး 1)။', 'Enter how many arrived (at least 1).': 'ရောက်ရှိသည့်အရေအတွက် ထည့်ပါ (အနည်းဆုံး 1)။',
    'Please check the form values (quantity and people at least 1, urgency 1 to 5).': 'ဖောင်တန်ဖိုးများကို စစ်ဆေးပါ (အရေအတွက်နှင့် လူဦးရေ အနည်းဆုံး 1၊ အရေးပေါ်မှု 1 မှ 5)။',
    'We could not reach the server. Check your connection and try again.': 'ဆာဗာသို့ ဆက်သွယ်၍ မရပါ။ အင်တာနက်ကို စစ်ဆေးပြီး ထပ်ကြိုးစားပါ။',
    'Choose a location first: use my location, search an address, or click the map.': 'တည်နေရာကို အရင်ရွေးပါ - ကျွန်ုပ်၏တည်နေရာကို သုံးပါ၊ လိပ်စာရှာပါ သို့မဟုတ် မြေပုံကို နှိပ်ပါ။',
    'Searching...': 'ရှာနေသည်...', 'Finding address...': 'လိပ်စာ ရှာနေသည်...'
  };
  delete MY['Ongoing_hardship']; delete MY['Not received '];
  MY['Ongoing hardship'] = 'ဆက်လက်ကြုံတွေ့နေရသော အခက်အခဲ';
  Object.entries(CAT).forEach(([k, v]) => { MY[k] = v; });
  Object.assign(MY, {
    'Confirmed': 'အတည်ပြုပြီး', 'Confirm donation': 'လှူဒါန်းမှု အတည်ပြုမည်', 'Waiting to be confirmed': 'အတည်ပြုရန် စောင့်ဆိုင်းနေသည်',
    'Phone the donor to check the donation is real, then press Confirm donation. Press Reject if it looks fake.': 'လှူဒါန်းသူကို ဖုန်းခေါ်ပြီး လှူဒါန်းမှု အစစ်အမှန်ဟု စစ်ဆေးပါ၊ ထို့နောက် “လှူဒါန်းမှု အတည်ပြုမည်” ကို နှိပ်ပါ။ အတုဟု ထင်ပါက “ပယ်ချမည်” ကို နှိပ်ပါ။',
    'Confirmed, waiting to arrive': 'အတည်ပြုပြီး ရောက်ရှိရန် စောင့်ဆိုင်းနေသည်',
    'These donations were declined and never counted as stock.': 'ဤလှူဒါန်းမှုများကို ငြင်းပယ်ထားပြီး လက်ကျန်အဖြစ် မရေတွက်ပါ။',
    'Every donation, newest first. Offered ones need checking, confirmed ones are waiting for the goods.': 'လှူဒါန်းမှုအားလုံး၊ အသစ်ဆုံးအရင်။ “လှူဒါန်းထားသည်” များကို စစ်ဆေးရန်လိုပြီး “အတည်ပြုပြီး” များသည် ပစ္စည်းရောက်ရှိရန် စောင့်ဆိုင်းနေပါသည်။',
    'Waiting for a coordinator to check your donation.': 'သင့်လှူဒါန်းမှုကို ညှိနှိုင်းရေးမှူး စစ်ဆေးရန် စောင့်ဆိုင်းနေပါသည်။',
    'Confirmed. A coordinator will mark it received when it arrives.': 'အတည်ပြုပြီးပါပြီ။ ရောက်ရှိသည့်အခါ ညှိနှိုင်းရေးမှူးက လက်ခံရရှိကြောင်း မှတ်သားပါမည်။',
    'Not accepted. Message a coordinator if you think this is a mistake.': 'လက်မခံပါ။ အမှားဖြစ်သည်ဟု ယူဆပါက ညှိနှိုင်းရေးမှူးထံ မက်ဆေ့ချ်ပို့ပါ။',
    'A coordinator checks each donation and confirms when it arrives. After that it joins our shared stock and is sent to verified requests, and every step is written in the open record.':
      'ညှိနှိုင်းရေးမှူးက လှူဒါန်းမှုတိုင်းကို စစ်ဆေးပြီး ရောက်ရှိသည့်အခါ အတည်ပြုပါမည်။ ထို့နောက် ၎င်းသည် ဘုံလက်ကျန်ပစ္စည်းထဲသို့ ဝင်ပြီး အတည်ပြုပြီးသော တောင်းဆိုမှုများထံ ပို့ဆောင်ပါမည်။ အဆင့်တိုင်းကို ပွင့်လင်းမှတ်တမ်းတွင် ရေးသွင်းထားပါသည်။',
    'After you call, record what happened. Verifying a request or confirming a donation with no confirmed check will ask you first.':
      'ဖုန်းခေါ်ပြီးနောက် ဖြစ်ပျက်ချက်ကို မှတ်တမ်းတင်ပါ။ အတည်ပြုထားသော စစ်ဆေးမှု မရှိဘဲ တောင်းဆိုမှု သို့မဟုတ် လှူဒါန်းမှုကို အတည်ပြုလျှင် အရင်မေးပါမည်။'
  });
  Object.assign(MY, {
    'Unverified': 'အတည်မပြုရသေးသော', 'Closed': 'ပိတ်သိမ်းပြီး', 'All': 'အားလုံး',
    'Request stage': 'တောင်းဆိုမှု အဆင့်', 'Donation stage': 'လှူဒါန်းမှု အဆင့်',
    'Waiting to be verified': 'အတည်ပြုရန် စောင့်ဆိုင်းနေသည်',
    'New requests. Phone the person, then press Verify, or Reject if it looks wrong.': 'တောင်းဆိုမှုအသစ်များ။ ၎င်းလူကို ဖုန်းခေါ်ပြီး “အတည်ပြုမည်” ကို နှိပ်ပါ၊ မှားနေပုံရပါက “ပယ်ချမည်” ကို နှိပ်ပါ။',
    'Aid has been taken out of stock. Press Start delivery when it is on its way.': 'အကူအညီကို လက်ကျန်မှ ထုတ်ပြီးပါပြီ။ လမ်းပေါ်ရောက်သည့်အခါ “ပို့ဆောင်မှု စတင်မည်” ကို နှိပ်ပါ။',
    'On its way. Press Mark delivered when it arrives.': 'လမ်းပေါ်တွင် ရှိနေသည်။ ရောက်ရှိသည့်အခါ “ပို့ဆောင်ပြီးဟု မှတ်မည်” ကို နှိပ်ပါ။',
    'Requests that have been delivered.': 'ပို့ဆောင်ပြီးစီးသော တောင်းဆိုမှုများ။',
    'Rejected or cancelled': 'ပယ်ချခံရ သို့မဟုတ် ပယ်ဖျက်ပြီး', 'These did not go ahead.': 'ဤတောင်းဆိုမှုများ ဆက်လက်မဆောင်ရွက်တော့ပါ။',
    'All requests': 'တောင်းဆိုမှုအားလုံး', 'Every request, newest first.': 'တောင်းဆိုမှုအားလုံး၊ အသစ်ဆုံးအရင်။',
    'Waiting to arrive': 'ရောက်ရှိရန် စောင့်ဆိုင်းနေသည်',
    'Press Confirm arrival when the goods reach you. Only then do they count as stock.': 'ပစ္စည်းများ ရောက်လာသည့်အခါ “ရောက်ရှိကြောင်း အတည်ပြုမည်” ကို နှိပ်ပါ။ ထိုအခါမှသာ လက်ကျန်ပစ္စည်းအဖြစ် ရေတွက်ပါမည်။',
    'These have arrived and are in stock.': 'ရောက်ရှိပြီး လက်ကျန်ထဲတွင် ရှိပါသည်။',
    'Marked as not received. Nothing was added to stock.': 'မရောက်ရှိဟု မှတ်သားထားသည်။ လက်ကျန်သို့ မည်သည့်အရာမျှ မထည့်ပါ။',
    'All donations': 'လှူဒါန်းမှုအားလုံး'
  });

  /* ---------- sentences with numbers or names in them ---------- */
  const VERB = { verified: 'အတည်ပြုပြီးပါပြီ', rejected: 'ပယ်ချပြီးပါပြီ', cancelled: 'ပယ်ဖျက်ပြီးပါပြီ', 'on its way': 'ပို့ဆောင်နေပါပြီ',
    'marked delivered': 'ပို့ဆောင်ပြီးဟု မှတ်သားပြီးပါပြီ', updated: 'ပြင်ဆင်ပြီးပါပြီ' };
  const ROLE = { Donor: 'လှူဒါန်းသူ', Requester: 'တောင်းဆိုသူ' };
  const c = w => CAT[w] || catLower[w] || w;
  const PATTERNS = [
    // cards
    [/^#(\d+) (Food|Water|Medicine|Shelter|Clothing)$/, (m) => `#${m[1]} ${c(m[2])}`],
    [new RegExp('^(' + catAny + ') ×(\\d+)$'), (m) => `${c(m[1])} ×${m[2]}`],
    [/^Donation #(\d+)$/, (m) => `လှူဒါန်းမှု #${m[1]}`],
    [/^Request #(\d+)$/, (m) => `တောင်းဆိုမှု #${m[1]}`],
    [/^(\d+) people$/, (m) => `${m[1]} ဦး`], [/^1 person$/, () => '1 ဦး'],
    [/^Requested (.+)$/, (m) => `တောင်းဆိုသည့်ရက် ${m[1]}`],
    [/^Sent (\d+) of (\d+)$/, (m) => `${m[2]} ခုအနက် ${m[1]} ခု ပို့ပြီး`],
    [/^In stock: (\d+)$/, (m) => `လက်ကျန်: ${m[1]}`],
    [/^In stock (\d+)$/, (m) => `လက်ကျန် ${m[1]}`],
    [/^Received (\d+)$/, (m) => `လက်ခံရရှိ ${m[1]}`],
    [/^Sent out (\d+)$/, (m) => `ပို့ပြီး ${m[1]}`],
    [/^(\d+) offered, not arrived yet$/, (m) => `${m[1]} ခု လှူထားပြီး မရောက်သေးပါ`],
    [/^(\d+) offered, (\d+) arrived\.$/, (m) => `${m[1]} ခု လှူထားပြီး ${m[2]} ခု ရောက်ရှိပါသည်။`],
    [/^Urgency (\d) of 5$/, (m) => `အရေးပေါ်မှု 5 အနက် ${m[1]}`],
    [/^(\d+) of (\d+) \(5 = critical\)$/, (m) => `${m[1]} / 5 (5 = အလွန်အရေးပေါ်)`],
    [/^All situations \((\d+)\)$/, (m) => `အခြေအနေအားလုံး (${m[1]})`],
    [/^(Flood|Earthquake|Fire|Storm|Ongoing hardship|Other) \((\d+)\)$/, (m) => `${MY[m[1]]} (${m[2]})`],
    [/^Send aid for request #(\d+)$/, (m) => `တောင်းဆိုမှု #${m[1]} အတွက် အကူအညီ ပို့မည်`],
    [/^Donation #(\d+) arrived\?$/, (m) => `လှူဒါန်းမှု #${m[1]} ရောက်ပြီလား။`],
    [new RegExp('^(' + catAny + '): (\\d+) requested(?:, (\\d+) already sent)?$'), (m) => `${c(m[1])}: ${m[2]} ခု တောင်းဆိုထားသည်` + (m[3] ? `၊ ${m[3]} ခု ပို့ပြီး` : '')],
    [new RegExp('^(' + catAny + '): (\\d+) offered$'), (m) => `${c(m[1])}: ${m[2]} ခု လှူဒါန်းထားသည်`],
    [/^How many (\w+) to send\?$/, (m) => `${c(m[1])} ဘယ်နှစ်ခု ပို့မလဲ။`],
    [/^How many (\w+) really arrived\?$/, (m) => `${c(m[1])} ဘယ်နှစ်ခု အမှန်တကယ် ရောက်ရှိသလဲ။`],
    [/^There is no (\w+) in stock yet\. Open the Donations tab and confirm the arrival of donated \w+ first\.$/, (m) => `${c(m[1])} လက်ကျန် မရှိသေးပါ။ လှူဒါန်းမှုများ တက်ဘ်ကိုဖွင့်ပြီး လှူထားသော ${c(m[1])} ရောက်ရှိကြောင်း အရင်အတည်ပြုပါ။`],
    [/^In stock: (\d+)\. This request still needs (\d+)\. You can send fewer than requested, because people sometimes ask for more than they need\.$/,
      (m) => `လက်ကျန်: ${m[1]}။ ဤတောင်းဆိုမှုသည် ${m[2]} ခု ထပ်လိုအပ်သေးသည်။ လူတို့သည် လိုအပ်သည်ထက် ပိုတောင်းတတ်သောကြောင့် တောင်းသည်ထက် လျှော့ပို့နိုင်ပါသည်။`],
    // dashboard
    [/^(\d+) requests? in total$/, (m) => `စုစုပေါင်း တောင်းဆိုမှု ${m[1]} ခု`], [/^(\d+) requests? delivered$/, (m) => `တောင်းဆိုမှု ${m[1]} ခု ပို့ဆောင်ပြီး`],
    [/^(\d+) received, (\d+) sent out$/, (m) => `${m[1]} ခု လက်ခံရရှိ၊ ${m[2]} ခု ပို့ပြီး`], [/^Average of (\d+) requests?$/, (m) => `တောင်းဆိုမှု ${m[1]} ခု၏ ပျမ်းမျှ`],
    [/^([\d.]+) hours$/, (m) => `${m[1]} နာရီ`], [/^(\d+) minutes$/, (m) => `${m[1]} မိနစ်`], [/^([\d.]+) days$/, (m) => `${m[1]} ရက်`],
    // stock movements
    [new RegExp('^([+\\u2212-])(\\d+) (' + catAny + ')$'), (m) => `${m[1]}${m[2]} ${c(m[3])}`],
    [/^donation #(\d+) arrived$/, (m) => `လှူဒါန်းမှု #${m[1]} ရောက်ရှိ`], [/^returned from request #(\d+)$/, (m) => `တောင်းဆိုမှု #${m[1]} မှ ပြန်သွင်း`],
    [/^sent to request #(\d+)$/, (m) => `တောင်းဆိုမှု #${m[1]} သို့ ပို့`],
    // details panel
    [/^Account created (.+)$/, (m) => `အကောင့်ဖွင့်သည့်ရက် ${m[1]}`], [/^Donations by this person: (\d+)$/, (m) => `ဤသူ၏ လှူဒါန်းမှုများ: ${m[1]}`],
    [/^Requests by this person: (\d+) \((\d+) delivered, (\d+) cancelled, (\d+) rejected\)$/, (m) => `ဤသူ၏ တောင်းဆိုမှုများ: ${m[1]} (ပို့ပြီး ${m[2]}၊ ပယ်ဖျက် ${m[3]}၊ ပယ်ချ ${m[4]})`],
    [/^Same phone number on (\d+) other accounts?$/, (m) => `တူညီသော ဖုန်းနံပါတ် အခြားအကောင့် ${m[1]} ခုတွင် ရှိသည်`],
    // names with roles in the chat
    [/^(.+) \((Donor|Requester)\)$/, (m) => `${m[1]} (${ROLE[m[2]]})`],
    [/^You · (.+)$/, (m) => `သင် · ${m[1]}`],
    [/^Hearthlight \(automatic update\) · (.+)$/, (m) => `Hearthlight (အလိုအလျောက် အသိပေးချက်) · ${m[1]}`],
    [/^(.+) \(coordinator\) · (.+)$/, (m) => `${m[1]} (ညှိနှိုင်းရေးမှူး) · ${m[2]}`],
    // toasts
    [/^Request #(\d+) (verified|rejected|cancelled|on its way|marked delivered|updated)\.$/, (m) => `တောင်းဆိုမှု #${m[1]} ${VERB[m[2]]}။`],
    [/^Sent (\d+) for request #(\d+)\. Stock updated and recorded in the ledger\.$/, (m) => `တောင်းဆိုမှု #${m[2]} အတွက် ${m[1]} ခု ပို့ပြီးပါပြီ။ လက်ကျန် ပြင်ဆင်ပြီး စာရင်းမှတ်တမ်းတွင် ရေးသွင်းပြီးပါပြီ။`],
    [/^Added (\d+) to stock and recorded in the ledger\.$/, (m) => `လက်ကျန်သို့ ${m[1]} ခု ထည့်ပြီး စာရင်းမှတ်တမ်းတွင် ရေးသွင်းပြီးပါပြီ။`],
    [/^Donation #(\d+) marked as not received\. Nothing was added to stock\.$/, (m) => `လှူဒါန်းမှု #${m[1]} ကို မရောက်ရှိဟု မှတ်သားပြီးပါပြီ။ လက်ကျန်သို့ မည်သည့်အရာမျှ မထည့်ပါ။`],
    // automatic messages from Hearthlight (the server writes these exact English sentences, see ChatService)
    [/^Your request #(\d+) was verified\. It is now waiting for aid\.$/, (m) => `သင့်တောင်းဆိုမှု #${m[1]} ကို အတည်ပြုပြီးပါပြီ။ ယခု အကူအညီ စောင့်ဆိုင်းနေပါသည်။`],
    [/^Aid for your request #(\d+) is on its way to you\.$/, (m) => `သင့်တောင်းဆိုမှု #${m[1]} အတွက် အကူအညီသည် သင့်ထံသို့ လမ်းပေါ်တွင် ရှိနေပါပြီ။`],
    [/^Your request #(\d+) was marked delivered\. Message us here if anything is missing\.$/, (m) => `သင့်တောင်းဆိုမှု #${m[1]} ကို ပို့ဆောင်ပြီးဟု မှတ်သားပြီးပါပြီ။ တစ်စုံတစ်ရာ လိုအပ်နေပါက ဤနေရာတွင် မက်ဆေ့ချ်ပို့ပါ။`],
    [/^Your request #(\d+) could not be verified and was rejected\. Message us here if you think this is a mistake\.$/, (m) => `သင့်တောင်းဆိုမှု #${m[1]} ကို အတည်မပြုနိုင်သဖြင့် ပယ်ချလိုက်ပါသည်။ အမှားဖြစ်သည်ဟု ယူဆပါက ဤနေရာတွင် မက်ဆေ့ချ်ပို့ပါ။`],
    [/^Your request #(\d+) was cancelled by a coordinator\.$/, (m) => `သင့်တောင်းဆိုမှု #${m[1]} ကို ညှိနှိုင်းရေးမှူးက ပယ်ဖျက်လိုက်ပါသည်။`],
    [/^Aid was sent for your request #(\d+): (\d+) of (\d+) (\w+) so far\.$/, (m) => `သင့်တောင်းဆိုမှု #${m[1]} အတွက် အကူအညီ ပို့ပြီးပါပြီ - ${c(m[4])} ${m[3]} ခုအနက် ယခုထိ ${m[2]} ခု။`],
    [/^Thank you! Your donation #(\d+) arrived: (\d+) (\w+) received\.$/, (m) => `ကျေးဇူးတင်ပါသည်! သင့်လှူဒါန်းမှု #${m[1]} ရောက်ရှိပါပြီ - ${c(m[3])} ${m[2]} ခု လက်ခံရရှိပါသည်။`],
    [/^Your donation #(\d+) was confirmed\. Thank you! A coordinator will mark it received when it arrives\.$/, (m) => `သင့်လှူဒါန်းမှု #${m[1]} ကို အတည်ပြုပြီးပါပြီ။ ကျေးဇူးတင်ပါသည်! ရောက်ရှိသည့်အခါ ညှိနှိုင်းရေးမှူးက လက်ခံရရှိကြောင်း မှတ်သားပါမည်။`],
    [/^Your donation #(\d+) could not be confirmed and was declined\. Message us here if you think this is a mistake\.$/, (m) => `သင့်လှူဒါန်းမှု #${m[1]} ကို အတည်မပြုနိုင်သဖြင့် ငြင်းပယ်လိုက်ပါသည်။ အမှားဖြစ်သည်ဟု ယူဆပါက ဤနေရာတွင် မက်ဆေ့ချ်ပို့ပါ။`],
    [/^Donation #(\d+) confirmed as real\. It counts as stock once the goods arrive\.$/, (m) => `လှူဒါန်းမှု #${m[1]} ကို အစစ်အမှန်အဖြစ် အတည်ပြုပြီးပါပြီ။ ပစ္စည်းရောက်ရှိမှသာ လက်ကျန်အဖြစ် ရေတွက်ပါမည်။`],
    [/^Donation #(\d+) rejected\. Nothing was added to stock\.$/, (m) => `လှူဒါန်းမှု #${m[1]} ကို ပယ်ချပြီးပါပြီ။ လက်ကျန်သို့ မည်သည့်အရာမျှ မထည့်ပါ။`],
    [/^Your donation #(\d+) was marked as not received\. Message us here if this is a mistake\.$/, (m) => `သင့်လှူဒါန်းမှု #${m[1]} ကို မရောက်ရှိဟု မှတ်သားထားပါသည်။ အမှားဖြစ်ပါက ဤနေရာတွင် မက်ဆေ့ချ်ပို့ပါ။`]
  ];

  const norm = s => s.replace(/\s+/g, ' ').trim();
  function one(s) {
    if (MY[s] != null) return MY[s];
    for (const [re, fn] of PATTERNS) { const m = s.match(re); if (m) return fn(m); }
    return null;
  }
  /** The Burmese for an English text, or null when there is none. */
  function tr(en) {
    const s = norm(en);
    if (!s) return null;
    const whole = one(s);
    if (whole != null) return whole;
    if (s.includes(' · ')) { // "Sent 30 of 80 · In stock: 23": translate each part
      const parts = s.split(' · '), out = parts.map(p => one(p));
      if (out.some(x => x != null)) return out.map((x, i) => x ?? parts[i]).join(' · ');
    }
    return null;
  }
  window.tr = en => (lang === 'my' && tr(en)) || en;

  /* ---------- applying it to the page ---------- */
  const SKIP = 'script,style,textarea,input,[data-notr],#whoName,.addr,.thread-top b';
  const origText = new WeakMap(), shownText = new WeakMap(); // text node -> English / what we last wrote
  const ATTRS = ['placeholder', 'aria-label', 'title'];
  const origAttr = new WeakMap();                              // element -> { attr: { en, shown } }

  function doText(node) {
    const cur = node.nodeValue;
    if (shownText.has(node) && shownText.get(node) === cur) { // this is our own Burmese text
      if (lang === 'en') { shownText.delete(node); node.nodeValue = origText.get(node); }
      return;
    }
    origText.set(node, cur); shownText.delete(node);          // new text from the page
    if (lang !== 'my' || !cur.trim()) return;
    const parent = node.parentElement;
    if (!parent || parent.closest(SKIP)) return;
    const t = tr(cur);
    if (t == null) return;
    const out = cur.match(/^\s*/)[0] + t + cur.match(/\s*$/)[0];
    shownText.set(node, out);
    node.nodeValue = out;
  }

  function doAttr(el, name) {
    if (!el.hasAttribute(name) || el.closest('[data-notr]')) return;
    const cur = el.getAttribute(name);
    const rec = origAttr.get(el) || {}, was = rec[name];
    if (was && was.shown === cur) {                            // our own Burmese
      if (lang === 'en') { el.setAttribute(name, was.en); delete rec[name]; }
      return;
    }
    if (lang !== 'my') return;
    const t = tr(cur);
    if (t == null) return;
    rec[name] = { en: cur, shown: t }; origAttr.set(el, rec);
    el.setAttribute(name, t);
  }

  function walk(root) {
    if (root.nodeType === 3) return doText(root);
    if (root.nodeType !== 1) return;
    const w = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    let n; const nodes = [];
    while ((n = w.nextNode())) nodes.push(n);
    nodes.forEach(doText);
    const els = root.querySelectorAll ? [root, ...root.querySelectorAll(ATTRS.map(a => `[${a}]`).join(','))] : [];
    els.forEach(el => ATTRS.forEach(a => doAttr(el, a)));
  }

  const observer = new MutationObserver(list => {
    for (const m of list) {
      if (m.type === 'childList') m.addedNodes.forEach(walk);
      else if (m.type === 'characterData') doText(m.target);
      else if (m.type === 'attributes') doAttr(m.target, m.attributeName);
    }
  });

  function setLang(next) {
    lang = next === 'my' ? 'my' : 'en';
    try { localStorage.setItem(KEY, lang); } catch (e) { /* fine */ }
    document.documentElement.lang = lang === 'my' ? 'my' : 'en';
    walk(document.body);
    button.textContent = lang === 'my' ? 'English' : 'မြန်မာ';
    button.setAttribute('aria-label', lang === 'my' ? 'Switch to English' : 'ဘာသာစကားကို မြန်မာသို့ ပြောင်းမည်');
  }

  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'btn quiet';
  button.setAttribute('data-notr', '');
  button.onclick = () => setLang(lang === 'my' ? 'en' : 'my');
  const foot = document.querySelector('.side-foot');
  if (foot) foot.insertBefore(button, foot.querySelector('.btn'));

  observer.observe(document.body, { childList: true, subtree: true, characterData: true, attributes: true, attributeFilter: ATTRS });
  setLang(lang);
})();
