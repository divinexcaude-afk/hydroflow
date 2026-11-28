package com.divine.hydroflow

data class Section(val title: String, val body: String, val foods: String)

object LearnContent {
    val sections = listOf(
        Section("Pani (Water)",
            "Pani body ka sabse zaroori nutrient hai. Ye body temperature control karta hai, joints aur muscles ko smooth rakhta hai, aur kidneys ke zariye waste bahar nikalta hai. Hydration kam ho to thakan, sar dard aur concentration ki kami ho sakti hai. Adults ke liye aam taur par din me 2 se 3 litre total fluid kaafi hota hai, jisme khana bhi shamil hai.",
            "Pani, nimbu paani, nariyal paani, tarbooz, kheera."),
        Section("Protein",
            "Protein amino acids se bana hota hai. Ye muscles, skin, hair aur enzymes banane me kaam aata hai, aur muscle repair ke liye roz chahiye. Ek common guideline hai 0.8 se 1.2 gram per kg body weight, jo activity level ke hisaab se badhta hai.",
            "Dal, paneer, anda, chicken, fish, soya, curd, milk, sprouts."),
        Section("Carbohydrates (Carbs)",
            "Carbs body ki main energy source hain. Ye glucose me toot kar dimaag aur muscles ko energy dete hain. Complex carbs (oats, brown rice, whole wheat) dheere energy dete hain aur fiber bhi dete hain, jabki simple sugar jaldi spike karti hai. Aam taur par roz ki calories ka lagbhag 45 se 60 percent carbs se aana achha mana jata hai.",
            "Oats, brown rice, roti, potato, fruits, daal, millets."),
        Section("Fats",
            "Fats energy dense hote hain (1 gram = 9 kcal). Ye hormones banane, vitamins A, D, E, K ko absorb karne, aur cell membranes ke liye zaroori hain. Unsaturated fats (nuts, olive oil, fish) heart ke liye better maane jate hain, jabki zyada fried food aur trans fat se bachna chahiye.",
            "Almonds, walnuts, peanut butter, olive oil, ghee (moderate), avocado, fish."),
        Section("Vitamins",
            "Vitamins micronutrients hain jo chhoti maatra me chahiye hote hain. Vitamin C immunity aur collagen ke liye, Vitamin D haddiyon aur immunity ke liye (dhoop se bhi banta hai), Vitamin B12 nerves aur red blood cells ke liye, aur Vitamin A aankhon ke liye zaroori hai. Inki kami se energy kam lagna, baal jhadna ya infections badhna ho sakta hai.",
            "Amla, orange, guava (C); dhoop aur fortified milk (D); eggs, dairy (B12); carrot, papaya (A); green leafy vegetables (K, folate)."),
        Section("Minerals",
            "Minerals body me kai kaam karte hain. Calcium haddiyon aur muscle contraction ke liye, Iron hemoglobin ke liye jo oxygen le jaata hai, Magnesium 300 se zyada enzyme reactions me, Potassium blood pressure aur heart rhythm ke liye, aur Zinc immunity aur healing ke liye zaroori hai. Balanced diet se zyadatar minerals mil jaate hain, par kami ho to doctor se check karwana chahiye.",
            "Milk aur curd (calcium), palak aur chana (iron), banana (potassium), kaddu ke beej aur badam (magnesium, zinc).")
    )
}
