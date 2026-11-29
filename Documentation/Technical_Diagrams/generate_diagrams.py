import os
import matplotlib.pyplot as plt
import matplotlib.patches as patches
import qrcode
from PIL import Image

out_dir = r"C:\Users\Asus\Desktop\bazaarbuzz-dup-antigravity\Documentation\Technical_Diagrams"
os.makedirs(out_dir, exist_ok=True)

# Common styling
BG_COLOR = "#FFFFFF"
BORDER_COLOR = "#C65D07"
BOX_BG = "#FDF2E9"
BOX_TEXT = "#2D1E12"
FONT_FAMILY = "sans-serif"

# 1. Architecture Diagram
def make_architecture():
    fig, ax = plt.subplots(figsize=(10, 8), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis('off')
    
    layers = [
        ("Presentation Layer", "Jetpack Compose UI  |  Material 3 Theming  |  BazaarBuzzViewModel  |  StateFlow", 78, 16, "#5E35B1", "#EDE7F6"),
        ("Domain Layer", "Domain Entities (BusinessProfile, GeneratedDraft, PosterConfig)  |  PresenceScoreCalculator  |  PosterContentHelper", 58, 16, "#1565C0", "#E3F2FD"),
        ("Data Layer", "FirebaseBazaarRepository  |  LocalPreferencesRepository  |  Firebase AI Logic SDK (Gemini)", 38, 16, "#2E7D32", "#E8F5E9"),
        ("Platform & Backend Services", "Cloud Firestore (UID Isolation)  |  Firebase Auth  |  App Check / Play Integrity  |  Android Native Canvas", 18, 16, "#C65D07", "#FDF2E9")
    ]
    
    for title, subtitle, y, h, border, fill in layers:
        rect = patches.FancyBboxPatch((10, y), 80, h, boxstyle="round,pad=1.5,rounding_size=2",
                                      edgecolor=border, facecolor=fill, linewidth=2)
        ax.add_patch(rect)
        ax.text(50, y + h*0.65, title, ha='center', va='center', fontsize=13, fontweight='bold', color=border)
        ax.text(50, y + h*0.28, subtitle, ha='center', va='center', fontsize=9.5, color="#333333")
        
    # Draw downward connecting arrows
    for y in [78, 58, 38]:
        ax.annotate('', xy=(50, y), xytext=(50, y+4),
                    arrowprops=dict(facecolor='#555555', edgecolor='#555555', width=1.5, headwidth=8, headlength=8))
        
    # Footer tag
    rect_tag = patches.FancyBboxPatch((15, 4), 70, 8, boxstyle="round,pad=1", edgecolor="#888888", facecolor="#F5F5F5", linewidth=1.5)
    ax.add_patch(rect_tag)
    ax.text(50, 8, "Offline-First Native Canvas Engine  |  Zero Third-Party Graphic Dependencies", ha='center', va='center', fontsize=9.5, fontweight='bold', color="#444444")
    
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_1_architecture.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_1_architecture.png")

# 2. Use Case Diagram
def make_use_case():
    fig, ax = plt.subplots(figsize=(10, 7.5), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis('off')
    
    # System boundary box
    sys_rect = patches.Rectangle((28, 5), 68, 90, edgecolor="#C65D07", facecolor="#FDFBF7", linewidth=2)
    ax.add_patch(sys_rect)
    ax.text(62, 91, "BazaarBuzz Marketing Assistant System", ha='center', va='center', fontsize=12, fontweight='bold', color="#C65D07")
    
    # Actor: Small Business Owner
    ax.plot([10, 10], [55, 67], color="#C65D07", lw=3) # body
    circle = patches.Circle((10, 72), 4, edgecolor="#C65D07", facecolor="#C65D07") # head
    ax.add_patch(circle)
    ax.plot([4, 16], [62, 62], color="#C65D07", lw=3) # arms
    ax.plot([10, 4], [55, 43], color="#C65D07", lw=3) # left leg
    ax.plot([10, 16], [55, 43], color="#C65D07", lw=3) # right leg
    ax.text(10, 36, "Small Business\nOwner (User)", ha='center', va='center', fontsize=10, fontweight='bold', color="#2D1E12")
    
    use_cases = [
        ("Sign In / Profile Onboarding", 80),
        ("Audit Online Presence Score", 68),
        ("Generate AI Social Post Draft", 56),
        ("Copy Visual Concept Prompt", 44),
        ("Compose Native Canvas Poster", 32),
        ("Review AI Poster Director Concept", 20),
        ("Schedule Post in Marketing Calendar", 9)
    ]
    
    for uc_text, y in use_cases:
        ellipse = patches.Ellipse((62, y), 54, 7.5, edgecolor="#C65D07", facecolor="#FFFFFF", linewidth=1.8)
        ax.add_patch(ellipse)
        ax.text(62, y, uc_text, ha='center', va='center', fontsize=9.5, fontweight='bold', color="#2D1E12")
        # Line from actor to ellipse
        ax.plot([15, 35], [55, y], color="#888888", lw=1.2, linestyle="-")
        
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_2_use_case.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_2_use_case.png")

# 3. Sequence Diagram
def make_sequence():
    fig, ax = plt.subplots(figsize=(11, 7.5), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis('off')
    
    actors = [
        ("Merchant", 10),
        ("ContentStudio", 30),
        ("BazaarViewModel", 52),
        ("GeminiService", 74),
        ("PosterRenderer", 92)
    ]
    
    for name, x in actors:
        rect = patches.FancyBboxPatch((x-8, 90), 16, 7, boxstyle="round,pad=0.5", edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=1.5)
        ax.add_patch(rect)
        ax.text(x, 93.5, name, ha='center', va='center', fontsize=8.5, fontweight='bold', color="#2D1E12")
        ax.plot([x, x], [88, 8], color="#999999", linestyle="--", lw=1)
        
    messages = [
        (10, 30, 82, "1. Select Platform & Enter Offer"),
        (30, 52, 74, "2. onGenerate(offer, tone)"),
        (52, 74, 66, "3. requestContent() [Primary 3.8]"),
        (74, 74, 58, "   Timeout / Unavailable -> Failover"),
        (74, 52, 50, "4. Return GeneratedDraft (3.5-lite)"),
        (52, 30, 42, "5. Update StateFlow (Draft ready)"),
        (30, 10, 34, "6. Display Caption, Tags & Visual Prompt"),
        (10, 52, 26, "7. Tap 'Design Poster for this Draft'"),
        (52, 92, 18, "8. renderPoster(config, offerText)"),
        (92, 10, 10, "9. Return Rendered Bitmap & Display")
    ]
    
    for x1, x2, y, txt in messages:
        if x1 == x2: # self call / note
            ax.text(x1, y, txt, ha='center', va='center', fontsize=7.5, color="#D32F2F", fontstyle='italic')
        else:
            ax.annotate('', xy=(x2, y), xytext=(x1, y),
                        arrowprops=dict(facecolor='#C65D07', edgecolor='#C65D07', width=1, headwidth=6, headlength=6))
            ax.text((x1+x2)/2, y+1.8, txt, ha='center', va='bottom', fontsize=7.5, color="#111111", fontweight='bold')
            
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_3_sequence.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_3_sequence.png")

# 4. Class Diagram
def make_class():
    fig, ax = plt.subplots(figsize=(10.5, 7.5), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis('off')
    
    classes = [
        ("BusinessProfile", ["+ id: String", "+ businessName: String", "+ category: String", "+ address: String", "+ openingHours: String", "+ presenceScore: Int"], 8, 55, 26, 38),
        ("GeneratedDraft", ["+ title: String", "+ caption: String", "+ hashtags: String", "+ visualPrompt: String", "+ targetPlatform: String", "+ isFallback: Boolean"], 38, 55, 26, 38),
        ("PosterConfig", ["+ headline: String", "+ supportingText: String", "+ offerBadgeText: String", "+ callToAction: String", "+ layout: LayoutEngine", "+ format: PosterFormat"], 68, 55, 26, 38),
        ("ScheduledPost", ["+ id: String", "+ title: String", "+ caption: String", "+ targetPlatform: String", "+ scheduleDate: Long", "+ status: PostStatus"], 8, 6, 26, 38),
        ("BazaarRepository (Interface)", ["+ getBusinessProfile(): Flow", "+ saveBusinessProfile(p)", "+ getScheduledPosts(): Flow", "+ saveScheduledPost(post)"], 38, 6, 26, 38),
        ("PosterRenderer", ["+ renderPoster(config): Bitmap", "- drawHeroOffer()", "- drawEditorial()", "- drawBadgeShowcase()"], 68, 6, 26, 38)
    ]
    
    for title, attrs, x, y, w, h in classes:
        rect = patches.Rectangle((x, y), w, h, edgecolor="#C65D07", facecolor="#FFFFFF", linewidth=1.8)
        ax.add_patch(rect)
        hdr = patches.Rectangle((x, y+h-7), w, 7, edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=1.8)
        ax.add_patch(hdr)
        ax.text(x + w/2, y + h - 3.5, title, ha='center', va='center', fontsize=8, fontweight='bold', color="#C65D07")
        
        curr_y = y + h - 11
        for a in attrs:
            ax.text(x + 1.5, curr_y, a, ha='left', va='center', fontsize=7, color="#222222")
            curr_y -= 4.2
            
    # Connector lines
    ax.plot([34, 38], [74, 74], color="#555555", lw=1.5)
    ax.plot([64, 68], [74, 74], color="#555555", lw=1.5)
    ax.plot([21, 21], [55, 44], color="#555555", lw=1.5)
    ax.plot([51, 51], [55, 44], color="#555555", lw=1.5)
    ax.plot([81, 81], [55, 44], color="#555555", lw=1.5)
    
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_4_class.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_4_class.png")

# 5. Activity Diagram
def make_activity():
    fig, ax = plt.subplots(figsize=(8, 9.5), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis('off')
    
    # Start node
    start = patches.Circle((50, 96), 2.5, facecolor="#C65D07", edgecolor="#C65D07")
    ax.add_patch(start)
    
    steps = [
        ("Sign In & Onboard Business Profile", 88),
        ("Display Dashboard & Online Presence Score", 77),
        ("Input Campaign Offer & Tone in Content Studio", 66),
        ("Request AI Draft (25s Timeout & Model Failover)", 55),
        ("Navigate to Poster Studio & Derive Offer Badge", 44),
        ("Select Layout Engine & Platform Aspect Ratio", 33),
        ("Optional: Review AI Poster Director Concept", 22),
        ("Schedule Campaign Post in Marketing Calendar", 11)
    ]
    
    prev_y = 96
    for text, y in steps:
        rect = patches.FancyBboxPatch((15, y-3.5), 70, 7, boxstyle="round,pad=0.8,rounding_size=2",
                                      edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=1.5)
        ax.add_patch(rect)
        ax.text(50, y, text, ha='center', va='center', fontsize=8.5, fontweight='bold', color="#2D1E12")
        
        # Arrow down
        ax.annotate('', xy=(50, y+3.5), xytext=(50, prev_y-3 if prev_y!=96 else 93.5),
                    arrowprops=dict(facecolor='#C65D07', edgecolor='#C65D07', width=1.2, headwidth=6, headlength=6))
        prev_y = y
        
    # End node
    end_outer = patches.Circle((50, 3), 2.5, facecolor="none", edgecolor="#C65D07", linewidth=1.5)
    end_inner = patches.Circle((50, 3), 1.5, facecolor="#C65D07", edgecolor="#C65D07")
    ax.add_patch(end_outer)
    ax.add_patch(end_inner)
    ax.annotate('', xy=(50, 5.5), xytext=(50, 7.5),
                arrowprops=dict(facecolor='#C65D07', edgecolor='#C65D07', width=1.2, headwidth=6, headlength=6))
    
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_5_activity.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_5_activity.png")

# 6. DFD Level 0
def make_dfd0():
    fig, ax = plt.subplots(figsize=(9, 4), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 40)
    ax.axis('off')
    
    # Entity: User
    u_rect = patches.Rectangle((8, 12), 22, 16, edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=2)
    ax.add_patch(u_rect)
    ax.text(19, 20, "Small Business\nOwner (User)", ha='center', va='center', fontsize=9.5, fontweight='bold', color="#2D1E12")
    
    # Process: 0 BazaarBuzz System
    circle = patches.Circle((75, 20), 14, edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=2)
    ax.add_patch(circle)
    ax.text(75, 23, "0", ha='center', va='center', fontsize=12, fontweight='bold', color="#C65D07")
    ax.text(75, 17, "BazaarBuzz\nMarketing System", ha='center', va='center', fontsize=9.5, fontweight='bold', color="#2D1E12")
    
    # Top arrow: User -> System
    ax.annotate('', xy=(61, 24), xytext=(30, 24),
                arrowprops=dict(facecolor='#C65D07', edgecolor='#C65D07', width=1.5, headwidth=7, headlength=7))
    ax.text(45.5, 26, "Profile info, Offer details, Customizations", ha='center', va='bottom', fontsize=8, color="#111111")
    
    # Bottom arrow: System -> User
    ax.annotate('', xy=(30, 16), xytext=(61, 16),
                arrowprops=dict(facecolor='#C65D07', edgecolor='#C65D07', width=1.5, headwidth=7, headlength=7))
    ax.text(45.5, 12, "Presence Score, AI Copy, Posters, Calendar", ha='center', va='top', fontsize=8, color="#111111")
    
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_6_dfd0.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_6_dfd0.png")

# 7. DFD Level 1
def make_dfd1():
    fig, ax = plt.subplots(figsize=(10, 8), dpi=300)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis('off')
    
    # Entity: User
    u_rect = patches.Rectangle((40, 82), 20, 12, edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=2)
    ax.add_patch(u_rect)
    ax.text(50, 88, "Small Business\nOwner", ha='center', va='center', fontsize=9, fontweight='bold', color="#2D1E12")
    
    # Processes
    procs = [
        ("1.0 Auth & Profile\nManagement", 15, 60),
        ("2.0 Presence Health\nAnalytics", 50, 60),
        ("3.0 AI Copy & Prompt\nSynthesis", 85, 60),
        ("4.0 Canvas Poster\nComposition", 25, 25),
        ("5.0 Marketing Calendar\nScheduling", 75, 25)
    ]
    
    for title, x, y in procs:
        circle = patches.Circle((x, y), 11, edgecolor="#C65D07", facecolor="#FFFFFF", linewidth=1.8)
        ax.add_patch(circle)
        ax.text(x, y, title, ha='center', va='center', fontsize=7.5, fontweight='bold', color="#2D1E12")
        
    # Data Stores
    stores = [
        ("D1: Business Profiles", 15, 42),
        ("D2: Generated Drafts", 85, 42),
        ("D3: Scheduled Posts", 50, 10)
    ]
    for s_name, x, y in stores:
        s_rect = patches.Rectangle((x-14, y-3.5), 28, 7, edgecolor="#C65D07", facecolor="#FDF2E9", linewidth=1.5)
        ax.add_patch(s_rect)
        ax.text(x, y, s_name, ha='center', va='center', fontsize=7.5, fontweight='bold', color="#C65D07")
        
    # Connectors
    ax.annotate('', xy=(15, 71), xytext=(40, 85), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(50, 71), xytext=(50, 82), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(85, 71), xytext=(60, 85), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(15, 46), xytext=(15, 49), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(85, 46), xytext=(85, 49), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(25, 36), xytext=(25, 42), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(75, 36), xytext=(75, 42), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    ax.annotate('', xy=(50, 14), xytext=(64, 25), arrowprops=dict(facecolor='#888888', edgecolor='#888888', width=1, headwidth=5, headlength=5))
    
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_4_7_dfd1.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_4_7_dfd1.png")

# 8. Gantt Chart
def make_gantt():
    fig, ax = plt.subplots(figsize=(10, 4.5), dpi=300)
    
    phases = [
        "Phase 1: Problem Analysis & Requirements",
        "Phase 2: Architecture & Firebase Integration",
        "Phase 3: AI Content Studio & Gemini Failover",
        "Phase 4: Native Canvas Poster Studio",
        "Phase 5: Marketing Calendar & Presence Score",
        "Phase 6: Testing, Device Validation & Final Report"
    ]
    starts = [0, 3, 6, 9, 12, 15]
    durations = [3, 3, 3, 3, 3, 3]
    
    y_pos = range(len(phases)-1, -1, -1)
    
    for i, y in enumerate(y_pos):
        ax.barh(y, durations[i], left=starts[i], height=0.55, align='center', color="#C65D07", edgecolor="#8D3B23", linewidth=1.2)
        
    ax.set_yticks(y_pos)
    ax.set_yticklabels(phases, fontsize=9, fontweight='bold', color="#2D1E12")
    ax.set_xlabel("Project Weeks (Approximate)", fontsize=10, fontweight='bold', color="#2D1E12")
    ax.set_xlim(0, 19)
    ax.grid(axis='x', linestyle='--', alpha=0.5)
    
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "fig_a_1_gantt.png"), bbox_inches='tight')
    plt.close()
    print("Generated fig_a_1_gantt.png")

# 9. QR Code
def make_qr():
    qr = qrcode.QRCode(
        version=1,
        error_correction=qrcode.constants.ERROR_CORRECT_H,
        box_size=10,
        border=2,
    )
    qr.add_data("https://github.com/kahkashanfatima49-ui/BazaarBuzz")
    qr.make(fit=True)
    img = qr.make_image(fill_color="#2D1E12", back_color="#FFFFFF")
    img.save(os.path.join(out_dir, "fig_c_1_qr.png"))
    print("Generated fig_c_1_qr.png")

if __name__ == "__main__":
    make_architecture()
    make_use_case()
    make_sequence()
    make_class()
    make_activity()
    make_dfd0()
    make_dfd1()
    make_gantt()
    make_qr()
    print("All diagrams generated successfully!")
