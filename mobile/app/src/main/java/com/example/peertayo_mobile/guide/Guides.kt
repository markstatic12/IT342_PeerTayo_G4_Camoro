package com.example.peertayo_mobile.guide

import com.example.peertayo_mobile.R

/** One thing Tayo says, standing beside the view [at]. Steps whose view isn't on the screen are skipped. */
class Step(val title: String, val text: String, val at: Int? = null, val next: String? = null)

/** What Tayo says on each screen. */
fun guideSteps(id: String, name: String, facilitator: Boolean): List<Step> = when (id) {
    "home" -> listOf(
        Step("Hi $name, I’m Tayo!", "PeerTayo is where groupmates rate each other’s work. Let me show you around. It takes less than a minute.", next = "Show me"),
        Step("To rate", "Everyone you still need to rate is in here. The yellow number tells you how many are left.", R.id.navRate),
        Step("My results", "This is how your group rated you: your average, all ten criteria, and what they wrote.", R.id.navResults),
        Step("Submitted", "The ratings you gave are kept here. You can look back at them, but you can’t change them.", R.id.navSubmitted),
        if (facilitator) Step("Your own forms", "Start here to send a form to your class or group. It’s four short steps, and I’ll be there to help.", R.id.navForms)
        else Step("Leading the group?", "Teachers and leaders can send their own forms from this menu. If you’re only rating groupmates, you can skip this.", R.id.account),
        Step("Need me again?", "Press this on any screen and I’ll explain what you’re looking at.", R.id.guide, "Got it")
    )
    "rate" -> listOf(
        Step("Will they know it’s you?", "It says so right here, under their name. Check it before you start.", R.id.guideWho),
        Step("One circle on every line", "Read the line, then press a circle. 1 is poor, 3 is fair, 5 is excellent. All ten lines need an answer.", R.id.guideLine),
        Step("Say it kindly", "You can add a comment if you like: one thing they did well, and one thing to work on.", R.id.guideComment),
        Step("Then submit", "You can’t change a rating after this, so give it one last look. Then you move on to the next person.", R.id.guideSubmit, "Start rating")
    )
    "to-rate" -> listOf(
        Step("Not sure who’s first?", "I’ve picked for you. This is the form that’s due soonest, so start here and work down.", R.id.guideNext),
        Step("One card for each form", "They’re in order of deadline, with the days you have left. The bar shows how many people you’ve rated.", R.id.guideCard),
        Step("Your name", "This tells you if your groupmates will see who gave the rating.", R.id.guideNames),
        Step("Pick a person", "Press Rate and answer ten lines. You can do one person now and the rest later.", R.id.guidePerson),
        Step("You’re clear", "Nobody is waiting on you. When someone sends your group a form, the names show up here.", R.id.guideEmpty)
    )
    "my-results" -> listOf(
        Step("Not out yet", "Your group has rated you on this one, but the results aren’t released. You’ll see them here once they are.", R.id.guideRelease),
        Step("Your average", "The form’s name is on top, then your average out of 5. Your highest and lowest criteria are below it.", R.id.guideScore),
        Step("One form or all of them", "Pick a form to see just that one, or go back to all of them together.", R.id.guideChoices),
        Step("One form or all of them", "Open the list to find one form, or go back to all of them together.", R.id.browse),
        Step("The ten criteria", "Longer bars are better. A red bar is below 3, so that’s the first thing to work on.", R.id.guideCriteria),
        Step("What they wrote", "Comments from your group. Names only appear if the form was set to show them.", R.id.guideComments),
        Step("Nothing here yet", "After your group rates you, your averages appear here once the results are released. You’ll get a notification.", R.id.guideEmpty)
    )
    "submitted" -> listOf(
        Step("Forms you’ve answered", "Pick one to see what you gave each person.", R.id.guidePicker),
        Step("Switch between people", "The number beside each name is the average you gave them.", R.id.guidePeople),
        Step("Nothing here yet", "After you rate a groupmate, you can look back at it here.", R.id.guideEmpty)
    )
    "new-form" -> listOf(
        Step("Four short steps", "Say what the form is for, add the group, choose if names show, then check it. You can go back to any step.", R.id.guideSteps),
        Step("Before you start", "Everyone you add needs a PeerTayo account first. The ten criteria are already in every form, so you don’t write any.", R.id.guidePanel),
        Step("Nothing is sent yet", "Your group only hears about the form when you press Send at the last step.", R.id.guideButtons, "Let’s go")
    )
    "edit-form" -> listOf(
        Step("What you can change", "The title, the instructions and the deadline. People and names are locked once a form is sent.", R.id.guidePanel),
        Step("Save when you’re done", "Nothing changes for the group until you save.", R.id.guideButtons)
    )
    "class" -> listOf(
        Step("You decide when", "Your group can’t see any of this yet. Press Release results when you’re ready, and everyone who was rated gets notified.", R.id.guideRelease),
        Step("The class at a glance", "The group’s average, how many ratings are in, and the strongest and lowest criteria.", R.id.guideStats),
        Step("One line for each person", "Darker blue is a higher score, and red is below 3. Slide it sideways for the rest, or open a name to read their comments.", R.id.guideRecord),
        Step("More you can do", "Extend the deadline if people are late, or save everything to open in Excel.", R.id.guideActions),
        Step("Waiting for ratings", "The averages fill in here as your group submits. They get a reminder before the deadline.", R.id.guideEmpty)
    )
    "person" -> listOf(
        Step("One person’s average", "Everything the group gave this person on this form, averaged out of 5.", R.id.guideScore),
        Step("See each rating", "Switch here to see who gave which score. It’s only there when names are shown.", R.id.guideViews),
        Step("No ratings yet", "Their scores appear here as groupmates submit.", R.id.guideEmpty)
    )
    "forms" -> listOf(
        Step("Your forms, sorted", "Press a box to see only those. “Needs a look” means a deadline is near or nobody answered.", R.id.guideViews),
        Step("Open a form", "Press the title for the class results. The three dots let you release the results, extend the deadline and more.", R.id.guideRow),
        Step("Your first form", "Press New form, add your group and set a deadline. I’ll walk you through it.", R.id.guideEmpty)
    )
    "settings" -> listOf(
        Step("Your name", "This is what groupmates see on every form, so use the name they know.", R.id.guideDetails),
        Step("What reaches you", "Turn off any news you don’t need. These switches cover both the bell and your email.", R.id.guidePrefs)
    )
    else -> emptyList()
}
