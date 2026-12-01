private UUID supremeLeaderId = null;
    private boolean dictatorSkinHidden = false;

    public void enactMilitaryDictatorship(UUID leaderId, String leaderName) {
        this.regime = RegimeType.MILITARY_DICTATORSHIP;
        this.supremeLeaderId = leaderId;
        this.supremeLeaderName = leaderName;
        this.dictatorSkinHidden = false; // при вступлении в должность скин ставится обязательно
        this.freeSpeech = Math.max(0, this.freeSpeech - 55);
        this.dictatorshipRebellionTicksLeft = 24000 * 3;
    }

    public boolean removePlayerForcedSkin(UUID playerId) {
        boolean changed = false;
        if (playerId.equals(supremeLeaderId) && !dictatorSkinHidden) {
            dictatorSkinHidden = true;
            changed = true;
        }
        if (playerSides.containsKey(playerId) && playerSides.get(playerId) != WarSide.NONE) {
            playerSides.put(playerId, WarSide.NONE);
            changed = true;
        }
        return changed;
    }

    public String getForcedSkinType(UUID playerId) {
        if (civilWarActive) {
            WarSide side = getPlayerSide(playerId);
            if (side == WarSide.REBEL) return "rebel";
            if (side == WarSide.MILITARY) return "military";
        }
        if (regime == RegimeType.MILITARY_DICTATORSHIP
                && playerId.equals(supremeLeaderId)
                && !dictatorSkinHidden) {
            return "dictator";
        }
        return "none";
    }